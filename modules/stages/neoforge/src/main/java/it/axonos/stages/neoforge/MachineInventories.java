package it.axonos.stages.neoforge;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;


final class MachineInventories {

    private MachineInventories() {
    }

    static void refresh(BlockEntity machine) {
        Level level = machine.getLevel();
        if (level == null) {
            return;
        }
        refresh(machine, level, null);
        for (Direction side : Direction.values()) {
            refresh(machine, level, side);
        }
    }

    private static void refresh(BlockEntity machine, Level level, @Nullable Direction side) {
        ResourceHandler<ItemResource> inventory = level.getCapability(Capabilities.Item.BLOCK, machine.getBlockPos(),
            machine.getBlockState(), machine, side);
        if (inventory == null) {
            return;
        }
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemResource item = inventory.getResource(slot);
            int amount = inventory.getAmountAsInt(slot);
            if (!item.isEmpty() && amount > 0 && canReinsert(inventory, slot, item, amount)) {
                reinsert(machine, level, inventory, slot, item, amount);
            }
        }
    }

    private static boolean canReinsert(ResourceHandler<ItemResource> inventory, int slot, ItemResource item, int amount) {
        try (Transaction attempt = Transaction.openRoot()) {
            return inventory.extract(slot, item, amount, attempt) == amount
                && inventory.insert(slot, item, amount, attempt) == amount;
        }
    }

    private static void reinsert(BlockEntity machine, Level level, ResourceHandler<ItemResource> inventory, int slot,
                                 ItemResource item, int amount) {
        int taken;
        try (Transaction removal = Transaction.openRoot()) {
            taken = inventory.extract(slot, item, amount, removal);
            removal.commit();
        }
        int returned;
        try (Transaction insertion = Transaction.openRoot()) {
            returned = inventory.insert(slot, item, taken, insertion);
            insertion.commit();
        }
        if (returned < taken) {
            Block.popResource(level, machine.getBlockPos(), item.toStack(taken - returned));
        }
    }
}
