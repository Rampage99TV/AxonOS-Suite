package it.axonos.items.server;

import it.axonos.core.network.AxonNetwork;
import it.axonos.items.AxonItemsCommon;
import it.axonos.items.DisabledItems;
import it.axonos.items.model.ItemRules;
import it.axonos.items.model.ItemSelector;
import it.axonos.items.network.ItemsMessagePayload;
import it.axonos.items.network.ItemsSyncPayload;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;


public final class ServerItems {

    private static final int RELOAD_DELAY = 60;
    private static final int CLEAN_INTERVAL = 20;

    @Nullable
    private static MinecraftServer server;
    private static volatile ItemRules rules = new ItemRules();
    private static volatile Map<ResourceLocation, Collection<ResourceLocation>> tags = Map.of();
    private static volatile Set<ResourceLocation> emptiedTags = Set.of();
    private static int reloadAt = -1;
    private static boolean reloading;

    private ServerItems() {
    }

    public static void start(MinecraftServer starting) {
        server = starting;
        reloadAt = -1;
        reloading = false;
        DisabledItems.setServerRunning(true);
        if (!DisabledItems.server().isEmpty()) {
            AxonItemsCommon.LOGGER.info("AxonOS Items: {} items disabled by {} rules", DisabledItems.server().size(), rules.rules().size());
        }
    }

    public static void stop() {
        server = null;
        rules = new ItemRules();
        tags = Map.of();
        emptiedTags = Set.of();
        DisabledItems.setServerRunning(false);
    }

    public static ItemRules rules() {
        return rules;
    }

    public static boolean wasEmptied(ResourceLocation tag) {
        return emptiedTags.contains(tag);
    }

    public static <T> Map<ResourceLocation, Collection<T>> filterTags(Map<ResourceLocation, Collection<T>> loaded) {
        Map<ResourceLocation, Collection<ResourceLocation>> raw = new HashMap<>();
        loaded.forEach((tag, values) -> raw.put(tag, ids(values)));
        tags = raw;
        ItemsStorage.load().ifPresent(found -> rules = found);
        resolve();
        Set<Item> disabled = DisabledItems.server();
        if (disabled.isEmpty()) {
            emptiedTags = Set.of();
            return loaded;
        }
        Map<ResourceLocation, Collection<T>> result = new HashMap<>(loaded);
        Set<ResourceLocation> emptied = new HashSet<>();
        loaded.forEach((tag, values) -> {
            List<T> kept = values.stream().filter(value -> !(itemOf(value) instanceof Item item && disabled.contains(item))).toList();
            if (kept.size() != values.size()) {
                result.put(tag, kept);
                if (kept.isEmpty()) {
                    emptied.add(tag);
                }
            }
        });
        emptiedTags = emptied;
        return result;
    }

    @Nullable
    private static Object itemOf(@Nullable Object value) {
        return value instanceof Holder<?> holder ? holder.value() : value;
    }

    private static Collection<ResourceLocation> ids(Collection<?> values) {
        List<ResourceLocation> result = new ArrayList<>(values.size());
        for (Object value : values) {
            if (itemOf(value) instanceof Item item) {
                result.add(BuiltInRegistries.ITEM.getKey(item));
            }
        }
        return result;
    }

    private static Collection<ResourceLocation> tag(ResourceLocation id) {
        return tags.getOrDefault(id, List.of());
    }

    private static void resolve() {
        List<Item> items = new ArrayList<>();
        for (ResourceLocation id : rules.resolve(BuiltInRegistries.ITEM.keySet(), ServerItems::tag)) {
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item != Items.AIR) {
                items.add(item);
            }
        }
        DisabledItems.setServer(items);
    }

    public static void setEnabled(ItemSelector target, boolean enabled) throws IOException {
        edit(edited -> {
            if (enabled) {
                edited.enable(target, BuiltInRegistries.ITEM.keySet(), ServerItems::tag);
            } else {
                edited.disable(target, BuiltInRegistries.ITEM.keySet(), ServerItems::tag);
            }
        });
    }

    public static void removeRule(String rule) throws IOException {
        edit(edited -> edited.remove(rule));
    }

    public static void setDeleteOwned(boolean deleteOwned) throws IOException {
        edit(edited -> edited.setDeleteOwned(deleteOwned));
    }

    private static void edit(Consumer<ItemRules> change) throws IOException {
        ItemRules edited = ItemRules.fromJson(rules.toJson());
        change.accept(edited);
        ItemsStorage.save(edited);
        use(edited);
    }

    public static boolean isReloading() {
        return reloading;
    }

    public static void readAgain() {
        ItemsStorage.load().ifPresent(ServerItems::use);
    }

    private static void use(ItemRules edited) {
        rules = edited;
        Set<Item> before = DisabledItems.server();
        resolve();
        syncAll();
        if (server != null && !before.equals(DisabledItems.server())) {
            reloadAt = server.getTickCount() + RELOAD_DELAY;
        }
    }

    public static void onTagsReady() {
        MinecraftServer running = server;
        if (running != null) {
            running.execute(ServerItems::syncAll);
        }
    }

    public static void tick(MinecraftServer ticking) {
        if (reloadAt >= 0 && !reloading && ticking.getTickCount() >= reloadAt) {
            reloadAt = -1;
            reload(ticking);
        }
        if (rules.deleteOwned() && !DisabledItems.server().isEmpty() && ticking.getTickCount() % CLEAN_INTERVAL == 0) {
            ticking.getPlayerList().getPlayers().forEach(ServerItems::clean);
        }
    }

    private static void reload(MinecraftServer running) {
        reloading = true;
        running.reloadResources(running.getPackRepository().getSelectedIds()).whenComplete((ignored, error) -> running.execute(() -> {
            reloading = false;
            if (error != null) {
                AxonItemsCommon.LOGGER.error("AxonOS Items could not reload recipes and loot", error);
            }
            for (ServerPlayer player : running.getPlayerList().getPlayers()) {
                if (ItemsServerHandler.canEdit(player)) {
                    ItemsServerHandler.reply(player, error == null, error == null ? "Recipes and loot updated" : "Reload failed, see the server log");
                }
            }
        }));
    }

    private static void clean(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (DisabledItems.contains(inventory.getItem(slot))) {
                inventory.setItem(slot, ItemStack.EMPTY);
            }
        }
        if (DisabledItems.contains(player.containerMenu.getCarried())) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
        }
    }

    private static void syncAll() {
        if (server != null) {
            server.getPlayerList().getPlayers().forEach(player -> sync(player, false, ""));
        }
    }

    public static void sync(ServerPlayer player, boolean open, String focus) {
        if (AxonNetwork.canSendToPlayer(player, ItemsSyncPayload.TYPE)) {
            List<Integer> ids = DisabledItems.server().stream().map(Item::getId).toList();
            AxonNetwork.sendToPlayer(player, new ItemsSyncPayload(open, focus, rules.rules(), ids, rules.deleteOwned()));
        }
    }
}
