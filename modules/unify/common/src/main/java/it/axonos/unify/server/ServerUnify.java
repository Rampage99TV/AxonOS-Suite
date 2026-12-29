package it.axonos.unify.server;

import it.axonos.core.network.AxonNetwork;
import it.axonos.core.util.AxonRegistryHelper;
import it.axonos.unify.model.MaterialGroup;
import it.axonos.unify.model.MaterialGroups;
import it.axonos.unify.model.Unification;
import it.axonos.unify.model.UnifySettings;
import it.axonos.unify.network.UnifySyncPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;


public final class ServerUnify {

    private static final int CONVERT_INTERVAL = 20;

    private static volatile UnifySettings settings = new UnifySettings();
    private static volatile Map<Item, Item> replacements = Map.of();

    private ServerUnify() {
    }

    public static UnifySettings settings() {
        return settings;
    }

    public static void activate(UnifySettings loaded, Unification unification) {
        Map<Item, Item> items = new IdentityHashMap<>();
        unification.replacements().forEach((from, to) -> AxonRegistryHelper.item(from).ifPresent(source ->
            AxonRegistryHelper.item(to).ifPresent(target -> items.put(source, target))));
        settings = loaded;
        replacements = items;
    }

    public static void changeOptions(UnifySettings loaded) {
        settings = loaded;
    }

    public static ItemStack unify(ItemStack stack) {
        Map<Item, Item> current = replacements;
        if (current.isEmpty() || stack.isEmpty()) {
            return stack;
        }
        Item target = current.get(stack.getItem());
        return target == null ? stack : stack.transmuteCopy(target, stack.getCount());
    }

    public static List<MaterialGroup> groups() {
        Map<String, List<String>> tags = new HashMap<>();
        AxonRegistryHelper.allItemTags().forEach(tag -> {
            String id = tag.location().toString();
            if (MaterialGroups.isMaterialTag(id)) {
                tags.put(id, AxonRegistryHelper.tagItems(tag).stream().map(item -> AxonRegistryHelper.itemId(item).toString()).toList());
            }
        });
        return MaterialGroups.find(tags);
    }

    public static void sync(ServerPlayer player, UnifySyncPayload.Open open, String focus) {
        if (AxonNetwork.canSendToPlayer(player, UnifySyncPayload.TYPE)) {
            UnifySettings current = settings;
            AxonNetwork.sendToPlayer(player, new UnifySyncPayload(open, focus, groups(), Map.copyOf(current.choices),
                current.hideInViewers, current.convertInventories));
        }
    }

    public static void tick(ServerPlayer player) {
        if (!settings.convertInventories || replacements.isEmpty() || player.isCreative() || player.isSpectator()
            || (player.tickCount + player.getId()) % CONVERT_INTERVAL != 0) {
            return;
        }
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            ItemStack unified = unify(stack);
            if (unified != stack) {
                inventory.setItem(slot, ItemStack.EMPTY);
                mergeIntoPartialStacks(inventory, unified);
                inventory.setItem(slot, unified);
            }
        }
    }

    private static void mergeIntoPartialStacks(Inventory inventory, ItemStack stack) {
        for (int slot = 0; slot < inventory.getContainerSize() && !stack.isEmpty(); slot++) {
            ItemStack present = inventory.getItem(slot);
            if (!present.isEmpty() && ItemStack.isSameItemSameComponents(present, stack)) {
                int moved = Math.min(stack.getCount(), present.getMaxStackSize() - present.getCount());
                if (moved > 0) {
                    present.grow(moved);
                    stack.shrink(moved);
                }
            }
        }
    }
}
