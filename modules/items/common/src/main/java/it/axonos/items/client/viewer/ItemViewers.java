package it.axonos.items.client.viewer;

import it.axonos.items.AxonItemsCommon;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


public final class ItemViewers {

    public interface Viewer {

        ItemStack hovered(Screen screen);

        void refresh();
    }

    private static final Map<String, Viewer> VIEWERS = new ConcurrentHashMap<>();

    private ItemViewers() {
    }

    public static void add(String name, Viewer viewer) {
        VIEWERS.put(name, viewer);
    }

    public static void remove(String name) {
        VIEWERS.remove(name);
    }

    public static ItemStack hovered(Screen screen) {
        for (Map.Entry<String, Viewer> viewer : VIEWERS.entrySet()) {
            try {
                ItemStack stack = viewer.getValue().hovered(screen);
                if (stack != null && !stack.isEmpty()) {
                    return stack;
                }
            } catch (RuntimeException | LinkageError e) {
                AxonItemsCommon.LOGGER.debug("{} has no item under the mouse", viewer.getKey(), e);
            }
        }
        return ItemStack.EMPTY;
    }

    public static void refresh() {
        VIEWERS.forEach((name, viewer) -> {
            try {
                viewer.refresh();
            } catch (RuntimeException | LinkageError e) {
                AxonItemsCommon.LOGGER.warn("{} could not refresh its item list", name, e);
            }
        });
    }
}
