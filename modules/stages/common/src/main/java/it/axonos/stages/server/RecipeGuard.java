package it.axonos.stages.server;

import it.axonos.stages.LockableIngredient;
import it.axonos.stages.StageLocks;
import it.axonos.stages.StageOwned;
import it.axonos.stages.model.LockType;
import it.axonos.stages.model.StageDefinition;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;


public final class RecipeGuard {

    private static final int MAX_NOTED = 32;
    private static final double ITEM_OWNER_RANGE = 32;

    private static final class Scope {

        @Nullable
        private final Scope parent;
        @Nullable
        private final BlockEntity machine;
        @Nullable
        private final Entity entity;
        @Nullable
        private UUID owner;
        private boolean resolved;
        @Nullable
        private String machineMod;
        @Nullable
        private List<StageDefinition> machineStages;
        @Nullable
        private StageDefinition machineRefusal;
        @Nullable
        private List<ItemStack> tested;
        @Nullable
        private List<RecipeLinks.Entry> refused;

        private Scope(@Nullable Scope parent, @Nullable BlockEntity machine, @Nullable Entity entity) {
            this.parent = parent;
            this.machine = machine;
            this.entity = entity;
        }

        private String machineMod() {
            if (machineMod == null) {
                machineMod = machine == null ? "" : BuiltInRegistries.BLOCK.getKey(machine.getBlockState().getBlock()).getNamespace();
            }
            return machineMod;
        }

        private List<StageDefinition> machineStages() {
            if (machineStages == null) {
                machineStages = machine == null ? List.of() : ServerStages.index().lockedMachines().getOrDefault(machineMod(), List.of());
            }
            return machineStages;
        }

        @Nullable
        private UUID owner() {
            if (machine != null) {
                return ((StageOwned) machine).axonos_stages$getOwner();
            }
            if (!resolved) {
                resolved = true;
                owner = ownerOf(entity);
            }
            return owner;
        }
    }

    @Nullable
    private static Scope current;
    @Nullable
    private static MinecraftServer server;

    private RecipeGuard() {
    }

    static void start(@Nullable MinecraftServer running) {
        server = running;
        current = null;
    }

    public static void reset() {
        current = null;
    }

    public static void enter(BlockEntity machine) {
        current = new Scope(current, machine, null);
    }

    public static void enter(Entity entity) {
        Scope scope = current;
        if (scope != null && scope.machine != null && entity instanceof Player) {
            current = new Scope(scope, scope.machine, null);
        } else {
            current = new Scope(scope, null, entity);
        }
    }

    public static void enterInside(BlockEntity machine) {
        Scope scope = current;
        if (((StageOwned) machine).axonos_stages$getOwner() != null || scope == null || scope.owner() == null) {
            current = new Scope(scope, machine, null);
        } else {
            current = new Scope(scope, scope.machine, scope.entity);
        }
    }

    public static boolean isGuarding() {
        return !inactive() && (current.machine != null || current.entity != null);
    }

    public static void pause() {
        if (server != null && server.isSameThread()) {
            current = new Scope(current, null, null);
        }
    }

    public static void resume() {
        if (server != null && server.isSameThread()) {
            exit();
        }
    }

    public static void exit(BlockEntity machine) {
        if (current != null && current.machine == machine) {
            exit();
        }
    }

    public static void exit() {
        Scope scope = current;
        if (scope == null) {
            return;
        }
        current = scope.parent;
        if (scope.machineRefusal != null && scope.tested != null) {
            note(scope, scope.machineRefusal, scope.tested.get(0));
            return;
        }
        if (scope.refused != null && scope.tested != null && scope.machine != null) {
            Scope outer = current;
            current = null;
            for (RecipeLinks.Entry entry : scope.refused) {
                if (entry.isMadeOf(scope.tested)) {
                    note(scope, missing(scope.owner(), entry.stages()), scope.tested.get(0));
                    break;
                }
            }
            current = outer;
        }
    }

    private static boolean inactive() {
        return current == null || server == null || !server.isSameThread() || !ServerStages.index().hasRules(LockType.RECIPES);
    }

    @Nullable
    private static UUID ownerOf(@Nullable Entity entity) {
        if (entity instanceof Player player) {
            return player.getUUID();
        }
        if (entity instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null) {
            return ownable.getOwnerUUID();
        }
        if (entity instanceof TraceableEntity traceable && traceable.getOwner() instanceof Player player) {
            return player.getUUID();
        }
        if (entity instanceof ItemEntity) {
            Player nearest = entity.level().getNearestPlayer(entity, ITEM_OWNER_RANGE);
            return nearest == null ? null : nearest.getUUID();
        }
        return null;
    }

    @Nullable
    public static UUID owner() {
        return current == null || server == null || !server.isSameThread() ? null : current.owner();
    }

    private static boolean isExempt(@Nullable UUID owner) {
        ServerPlayer player = owner == null || server == null ? null : server.getPlayerList().getPlayer(owner);
        return player != null && StageLocks.isExempt(player);
    }

    @Nullable
    private static StageDefinition missing(@Nullable UUID owner, List<StageDefinition> stages) {
        for (StageDefinition stage : stages) {
            if (!ServerStages.has(owner, stage)) {
                return isExempt(owner) ? null : stage;
            }
        }
        return null;
    }

    @Nullable
    private static StageDefinition missing(Scope scope, List<StageDefinition> stages) {
        if (stages.isEmpty()) {
            return null;
        }
        UUID owner = scope.owner();
        return owner == null && scope.machine == null ? null : missing(owner, stages);
    }

    private static void note(Scope scope, @Nullable StageDefinition stage, ItemStack input) {
        if (stage == null) {
            return;
        }
        if (scope.entity instanceof ServerPlayer player) {
            StageLocks.deny(player, stage);
        } else if (scope.machine != null) {
            ((StageOwned) scope.machine).axonos_stages$setBlocked(stage, input);
            WaitingMachines.add(scope.machine);
        }
    }

    public static boolean isStopped(BlockEntity machine) {
        if (server == null || !ServerStages.index().hasRules(LockType.BLOCKS)) {
            return false;
        }
        UUID owner = ((StageOwned) machine).axonos_stages$getOwner();
        return owner != null && missing(owner, ServerStages.index().block(machine.getBlockState().getBlock())) != null;
    }

    private static List<StageDefinition> stagesOf(RecipeHolder<?> recipe) {
        return ServerStages.index().recipe(recipe, server.registryAccess(), current.machineMod());
    }

    public static boolean refuses(RecipeHolder<?> recipe) {
        if (inactive() || server == null) {
            return false;
        }
        return missing(current, stagesOf(recipe)) != null;
    }

    public static void refused(RecipeHolder<?> recipe, RecipeInput input) {
        if (inactive() || server == null) {
            return;
        }
        ItemStack first = ItemStack.EMPTY;
        for (int slot = 0; slot < input.size() && first.isEmpty(); slot++) {
            first = input.getItem(slot);
        }
        note(current, missing(current, stagesOf(recipe)), first);
    }

    public static boolean refuses(LockableIngredient ingredient, @Nullable ItemStack stack) {
        if (inactive()) {
            return false;
        }
        Scope scope = current;
        RecipeLinks.Link link = ingredient.axonos_stages$getLink();
        if (refusesMachine(scope, link, stack)) {
            return true;
        }
        if (link == null || link.isShared() || link.entries().isEmpty()) {
            return false;
        }
        if (link.isCrafting() && scope.machine == null) {
            return false;
        }
        for (RecipeLinks.Entry entry : link.entries()) {
            if (missing(scope, entry.stages()) == null) {
                return false;
            }
        }
        if (stack != null && !stack.isEmpty() && scope.machine != null) {
            remember(scope, link, stack);
        }
        return true;
    }

    private static boolean refusesMachine(Scope scope, @Nullable RecipeLinks.Link link, @Nullable ItemStack stack) {
        StageDefinition stage = stack != null && stack.isEmpty() ? null : missing(scope, scope.machineStages());
        if (stage == null) {
            return false;
        }
        List<List<StageDefinition>> exceptions = link == null ? null : link.exceptions(scope.machineMod());
        if (exceptions != null) {
            for (List<StageDefinition> stages : exceptions) {
                if (missing(scope, stages) == null) {
                    return false;
                }
            }
        }
        if (stack != null && scope.tested == null) {
            scope.tested = new ArrayList<>(List.of(stack.copy()));
            scope.machineRefusal = stage;
        }
        return true;
    }

    private static void remember(Scope scope, RecipeLinks.Link link, ItemStack stack) {
        if (scope.tested == null || scope.refused == null) {
            scope.tested = new ArrayList<>();
            scope.refused = new ArrayList<>();
        }
        if (scope.tested.size() < MAX_NOTED && scope.tested.stream().noneMatch(known -> known.is(stack.getItem()))) {
            scope.tested.add(stack.copy());
        }
        for (RecipeLinks.Entry entry : link.entries()) {
            if (scope.refused.size() < MAX_NOTED && !scope.refused.contains(entry)) {
                scope.refused.add(entry);
            }
        }
    }
}
