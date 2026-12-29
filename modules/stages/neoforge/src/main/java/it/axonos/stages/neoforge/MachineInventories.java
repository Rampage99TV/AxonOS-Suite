package it.axonos.stages.neoforge;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;


final class MachineInventories {

    private MachineInventories() {
    }

    static void refresh(BlockEntity machine) {
        Level level = machine.getLevel();
        if (level == null) {
            return;
        }
        Set<IItemHandlerModifiable> inventories = Collections.newSetFromMap(new IdentityHashMap<>());
        collect(inventories, machine instanceof IItemHandler handler ? handler : null);
        collect(inventories, level.getCapability(Capabilities.ItemHandler.BLOCK, machine.getBlockPos(), machine.getBlockState(), machine, null));
        for (Direction side : Direction.values()) {
            collect(inventories, level.getCapability(Capabilities.ItemHandler.BLOCK, machine.getBlockPos(), machine.getBlockState(), machine, side));
        }
        for (IItemHandlerModifiable inventory : inventories) {
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (!stack.isEmpty()) {
                    ItemStack copy = stack.copy();
                    inventory.setStackInSlot(slot, copy.copy());
                    inventory.setStackInSlot(slot, ItemStack.EMPTY);
                    inventory.setStackInSlot(slot, copy);
                }
            }
        }
    }

    private static void collect(Set<IItemHandlerModifiable> inventories, IItemHandler handler) {
        if (handler instanceof IItemHandlerModifiable modifiable) {
            inventories.add(modifiable);
        }
    }
}
