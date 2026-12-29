package it.axonos.stages.server;

import it.axonos.core.network.AxonNetwork;
import it.axonos.stages.AxonStagesCommon;
import it.axonos.stages.StageLocks;
import it.axonos.stages.model.LockType;
import it.axonos.stages.model.Selector;
import it.axonos.stages.model.StageDefinition;
import it.axonos.stages.model.StageIndex;
import it.axonos.stages.model.UnlockCondition;
import it.axonos.stages.network.StageProgressPayload;
import it.axonos.stages.network.StageSyncPayload;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Predicate;


public final class ServerStages {

    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int EVALUATE_INTERVAL = 20;
    private static final int MUST_RESET = -1;
    private static final int MAX_LINK_ATTEMPTS = 5;

    @Nullable
    private static MinecraftServer server;
    private static volatile StageIndex index = StageIndex.EMPTY;
    private static volatile boolean linked;
    private static volatile Collection<RecipeHolder<?>> clientCopy = List.of();
    private static int linkAttempts;

    private ServerStages() {
    }

    public static void start(MinecraftServer starting) {
        server = starting;
        RecipeGuard.start(starting);
        load();
    }

    public static void stop() {
        server = null;
        index = StageIndex.EMPTY;
        RecipeGuard.start(null);
        RecipeLinks.clear();
        WaitingMachines.clear();
        clientCopy = List.of();
        linked = false;
    }

    public static void relink() {
        index.clearCache();
        linked = false;
    }

    public static void setClientCopy(Collection<RecipeHolder<?>> recipes) {
        clientCopy = recipes;
        linked = false;
    }

    public static void link() {
        if (!linked && server != null) {
            linked = true;
            if (RecipeLinks.rebuild(server, index, clientCopy)) {
                linkAttempts = 0;
            } else if (++linkAttempts < MAX_LINK_ATTEMPTS) {
                linked = false;
            }
            WaitingMachines.retry();
        }
        WaitingMachines.tick();
    }

    public static StageIndex index() {
        return index;
    }

    private static int load() {
        Map<String, StageDefinition> stages = StageStorage.load();
        index = new StageIndex(stages.values());
        linked = false;
        AxonStagesCommon.LOGGER.info("AxonOS Stages: {} stages loaded", stages.size());
        return stages.size();
    }

    public static int reload() {
        int count = load();
        if (server != null) {
            server.getPlayerList().getPlayers().forEach(player -> sync(player, false));
        }
        return count;
    }

    public static boolean has(@Nullable UUID player, StageDefinition stage) {
        if (server == null) {
            return false;
        }
        StageProgressData data = StageProgressData.get(server);
        if (stage.global) {
            return data.global().contains(stage.id);
        }
        StageProgressData.PlayerProgress progress = player == null ? null : data.find(player);
        return progress != null && progress.unlocked.contains(stage.id);
    }

    public static <I extends RecipeInput, T extends Recipe<I>> Optional<RecipeHolder<T>> firstAllowed(
        ServerLevel level, RecipeType<T> type, I input, Predicate<RecipeHolder<?>> allowed) {
        for (RecipeHolder<?> holder : level.recipeAccess().getRecipes()) {
            if (holder.value().getType() == type) {
                @SuppressWarnings("unchecked")
                RecipeHolder<T> recipe = (RecipeHolder<T>) holder;
                if (allowed.test(recipe) && matches(recipe.value(), input, level)) {
                    return Optional.of(recipe);
                }
            }
        }
        return Optional.empty();
    }

    private static <I extends RecipeInput> boolean matches(Recipe<I> recipe, I input, ServerLevel level) {
        RecipeGuard.pause();
        try {
            return recipe.matches(input, level);
        } finally {
            RecipeGuard.resume();
        }
    }

    public static List<String> unlocked(UUID player) {
        List<String> result = new ArrayList<>();
        for (StageDefinition stage : index.stages()) {
            if (has(player, stage)) {
                result.add(stage.id);
            }
        }
        return result;
    }

    public static boolean grant(UUID player, StageDefinition stage) {
        if (server == null) {
            return false;
        }
        StageProgressData data = StageProgressData.get(server);
        boolean added = stage.global ? data.global().add(stage.id) : data.player(player).unlocked.add(stage.id);
        if (!added) {
            return false;
        }
        data.setDirty();
        WaitingMachines.retry();
        announce(player, stage, stage.id);
        return true;
    }

    public static boolean revoke(UUID player, StageDefinition stage) {
        if (server == null) {
            return false;
        }
        StageProgressData data = StageProgressData.get(server);
        boolean removed = stage.global ? data.global().remove(stage.id) : data.player(player).unlocked.remove(stage.id);
        if (stage.global) {
            data.allPlayers().forEach(progress -> resetCounters(progress, stage));
        }
        resetCounters(data.player(player), stage);
        data.setDirty();
        if (removed) {
            announce(player, stage, "");
        }
        return removed;
    }

    private static void resetCounters(StageProgressData.PlayerProgress progress, StageDefinition stage) {
        for (UnlockCondition condition : stage.unlock.conditions) {
            String key = counterKey(stage, condition);
            if (condition.type.live()) {
                progress.counters.put(key, MUST_RESET);
            } else {
                progress.counters.remove(key);
            }
        }
    }

    private static void announce(UUID player, StageDefinition stage, String granted) {
        if (server == null) {
            return;
        }
        if (stage.global) {
            server.getPlayerList().getPlayers().forEach(online -> syncProgress(online, granted));
        } else {
            ServerPlayer online = server.getPlayerList().getPlayer(player);
            if (online != null) {
                syncProgress(online, granted);
            }
        }
    }

    public static void sync(ServerPlayer player, boolean open) {
        sync(player, open, "");
    }

    public static void sync(ServerPlayer player, boolean open, String focus) {
        if (!AxonNetwork.canSendToPlayer(player, StageSyncPayload.TYPE)) {
            return;
        }
        List<String> definitions = index.stages().stream().map(stage -> stage.toJson().toString()).toList();
        AxonNetwork.sendToPlayer(player, new StageSyncPayload(open, focus, definitions,
            unlocked(player.getUUID())));
    }

    private static void syncProgress(ServerPlayer player, String granted) {
        if (AxonNetwork.canSendToPlayer(player, StageProgressPayload.TYPE)) {
            AxonNetwork.sendToPlayer(player, new StageProgressPayload(unlocked(player.getUUID()), granted));
        }
    }

    public static void tick(ServerPlayer player) {
        StageIndex current = index;
        if (current.stages().isEmpty() || server == null) {
            return;
        }
        if (current.hasRules(LockType.ITEMS) && player.isAlive()) {
            removeLockedArmor(player);
        }
        if (player.tickCount % EVALUATE_INTERVAL == 0) {
            evaluate(player);
        }
    }

    private static void removeLockedArmor(ServerPlayer player) {
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = player.getItemBySlot(slot);
            StageDefinition stage = stack.isEmpty() ? null : StageLocks.item(player, stack);
            if (stage != null) {
                player.setItemSlot(slot, ItemStack.EMPTY);
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false, Prediction.SERVER_ONLY);
                }
                StageLocks.deny(player, stage);
            }
        }
    }

    public static void onCrafted(ServerPlayer player, ItemStack stack, int amount) {
        count(player, UnlockCondition.Type.CRAFT, target -> matchesItem(target, stack), amount);
    }

    public static void onKilled(ServerPlayer player, Entity entity) {
        count(player, UnlockCondition.Type.KILL, target -> {
            Selector selector = Selector.parse(target);
            return selector != null && selector.matches(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()),
                tag -> entity.is(TagKey.create(Registries.ENTITY_TYPE, tag)), null);
        }, 1);
    }

    private static boolean matchesItem(String target, ItemStack stack) {
        Selector selector = Selector.parse(target);
        return selector != null && !stack.isEmpty() && selector.matches(BuiltInRegistries.ITEM.getKey(stack.getItem()),
            tag -> StageIndex.itemInTag(stack.getItem(), tag), null);
    }

    private static String counterKey(StageDefinition stage, UnlockCondition condition) {
        return stage.id + "|" + condition.key();
    }

    private static void count(ServerPlayer player, UnlockCondition.Type type, Predicate<String> matches, int amount) {
        if (server == null || amount <= 0) {
            return;
        }
        for (StageDefinition stage : List.copyOf(index.stages())) {
            for (UnlockCondition condition : stage.unlock.conditions) {
                if (condition.type == type && !has(player.getUUID(), stage) && matches.test(condition.target)) {
                    StageProgressData data = StageProgressData.get(server);
                    data.player(player.getUUID()).counters.merge(counterKey(stage, condition), amount,
                        (a, b) -> Math.min(condition.required(), a + b));
                    data.setDirty();
                }
            }
        }
    }

    public static void evaluate(ServerPlayer player) {
        if (server == null) {
            return;
        }
        for (StageDefinition stage : List.copyOf(index.stages())) {
            if (stage.unlock.conditions.isEmpty() || has(player.getUUID(), stage)) {
                continue;
            }
            int done = 0;
            for (UnlockCondition condition : stage.unlock.conditions) {
                if (isDone(player, stage, condition)) {
                    done++;
                }
            }
            boolean complete = stage.unlock.mode == StageDefinition.Mode.ANY ? done > 0 : done == stage.unlock.conditions.size();
            if (complete && hasRequired(player, stage)) {
                grant(player.getUUID(), stage);
            }
        }
    }

    private static boolean hasRequired(ServerPlayer player, StageDefinition stage) {
        for (String id : stage.requires) {
            StageDefinition required = index.stage(id);
            if (required != null && !has(player.getUUID(), required)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isDone(ServerPlayer player, StageDefinition stage, UnlockCondition condition) {
        StageProgressData data = StageProgressData.get(server);
        Map<String, Integer> counters = data.player(player.getUUID()).counters;
        String key = counterKey(stage, condition);
        int stored = counters.getOrDefault(key, 0);
        if (!condition.type.live()) {
            return stored >= condition.required();
        }
        if (stored > 0) {
            return true;
        }
        boolean satisfied = isSatisfiedNow(player, condition);
        if (stored == MUST_RESET) {
            if (!satisfied) {
                counters.remove(key);
                data.setDirty();
            }
            return false;
        }
        if (satisfied) {
            counters.put(key, 1);
            data.setDirty();
        }
        return satisfied;
    }

    private static boolean isSatisfiedNow(ServerPlayer player, UnlockCondition condition) {
        return switch (condition.type) {
            case ADVANCEMENT -> {
                Identifier id = Identifier.tryParse(condition.target);
                AdvancementHolder advancement = id == null ? null : player.level().getServer().getAdvancements().get(id);
                yield advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
            }
            case ITEM -> {
                int total = 0;
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    ItemStack stack = player.getInventory().getItem(i);
                    if (matchesItem(condition.target, stack)) {
                        total += stack.getCount();
                    }
                }
                yield total >= condition.required();
            }
            case DIMENSION -> player.level().dimension().identifier().toString().equals(condition.target);
            default -> false;
        };
    }

    public static List<String> stageIds() {
        return new ArrayList<>(new TreeSet<>(index.stages().stream().map(stage -> stage.id).toList()));
    }
}
