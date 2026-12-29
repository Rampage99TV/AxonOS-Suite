package it.axonos.items;

import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.Set;


public final class DisabledItems {

    private static volatile Set<Item> server = Set.of();
    private static volatile Set<Item> client = Set.of();
    private static volatile boolean serverRunning;

    private DisabledItems() {
    }

    public static boolean contains(Item item) {
        return (serverRunning ? server : client).contains(item);
    }

    public static boolean contains(ItemStack stack) {
        return !stack.isEmpty() && contains(stack.getItem());
    }

    public static boolean containsOnServer(Item item) {
        return server.contains(item);
    }

    public static Set<Item> server() {
        return server;
    }

    public static Set<Item> client() {
        return client;
    }

    public static void setServer(Collection<Item> items) {
        server = copy(items);
    }

    public static void setClient(Collection<Item> items) {
        client = copy(items);
    }

    public static void setServerRunning(boolean running) {
        serverRunning = running;
        if (!running) {
            server = Set.of();
        }
    }

    private static Set<Item> copy(Collection<Item> items) {
        return items.isEmpty() ? Set.of() : new ReferenceOpenHashSet<>(items);
    }
}
