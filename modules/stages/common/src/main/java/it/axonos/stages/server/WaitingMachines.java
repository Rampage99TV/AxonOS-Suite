package it.axonos.stages.server;

import it.axonos.stages.AxonStagesCommon;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;


public final class WaitingMachines {

    private static final Set<BlockEntity> MACHINES = Collections.newSetFromMap(new WeakHashMap<>());
    private static Consumer<BlockEntity> loaderInventory = machine -> { };
    private static boolean requested;
    private static volatile int round;

    private WaitingMachines() {
    }

    public static void setLoaderInventory(Consumer<BlockEntity> refresher) {
        loaderInventory = refresher;
    }

    static void add(BlockEntity machine) {
        MACHINES.add(machine);
    }

    public static void retry() {
        requested = true;
    }

    public static int round() {
        return round;
    }

    static void clear() {
        MACHINES.clear();
        requested = false;
    }

    static void tick() {
        if (!requested) {
            return;
        }
        requested = false;
        round++;
        List<BlockEntity> machines = List.copyOf(MACHINES);
        MACHINES.clear();
        for (BlockEntity machine : machines) {
            if (!machine.isRemoved() && machine.hasLevel()) {
                refresh(machine);
            }
        }
    }

    private static void refresh(BlockEntity machine) {
        RecipeGuard.enter(machine);
        try {
            if (machine instanceof Container container) {
                for (int slot = 0; slot < container.getContainerSize(); slot++) {
                    ItemStack stack = container.getItem(slot);
                    if (!stack.isEmpty()) {
                        container.setItem(slot, stack.copy());
                    }
                }
            }
            loaderInventory.accept(machine);
            machine.setChanged();
        } catch (RuntimeException e) {
            AxonStagesCommon.LOGGER.warn("Could not refresh the machine at {}", machine.getBlockPos(), e);
        } finally {
            RecipeGuard.exit(machine);
        }
    }
}
