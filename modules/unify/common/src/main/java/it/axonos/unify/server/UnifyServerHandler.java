package it.axonos.unify.server;

import it.axonos.core.history.AxonHistory;
import it.axonos.core.network.AxonNetwork;
import it.axonos.unify.AxonUnifyCommon;
import it.axonos.unify.model.MaterialGroups;
import it.axonos.unify.model.UnifySettings;
import it.axonos.unify.network.UnifyApplyPayload;
import it.axonos.unify.network.UnifyResultPayload;
import it.axonos.unify.network.UnifySyncPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.Permissions;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.jetbrains.annotations.Nullable;


public final class UnifyServerHandler {

    public static final Permission PERMISSION = Permissions.COMMANDS_GAMEMASTER;

    private static final Map<UUID, UnifySettings> PENDING = new HashMap<>();
    private static boolean reloading;

    private UnifyServerHandler() {
    }

    public static boolean canEdit(ServerPlayer player) {
        return player.permissions().hasPermission(PERMISSION);
    }

    public static void stop() {
        PENDING.clear();
        reloading = false;
    }

    public static void onApply(UnifyApplyPayload payload, ServerPlayer player) {
        if (!canEdit(player)) {
            reply(player, false, "You need operator permission to change this");
            return;
        }
        if (reloading) {
            reply(player, false, "Recipes are already reloading, try again in a moment");
            return;
        }
        if (payload.first()) {
            PENDING.put(player.getUUID(), UnifyStorage.load());
        }
        UnifySettings next = PENDING.get(player.getUUID());
        if (next == null) {
            return;
        }
        payload.changes().forEach((tag, item) -> {
            if (item.isEmpty()) {
                next.choices.remove(tag);
            } else if (MaterialGroups.isMaterialTag(tag)) {
                next.choices.put(tag, item);
            }
        });
        if (!payload.last()) {
            return;
        }
        PENDING.remove(player.getUUID());
        next.hideInViewers = payload.hideInViewers();
        next.convertInventories = payload.convertInventories();
        try {
            AxonHistory.track(UnifyHistory.MODULE, player, UnifyHistory.note(UnifyStorage.load(), next), () -> UnifyStorage.save(next));
        } catch (IOException e) {
            AxonUnifyCommon.LOGGER.error("Cannot save the Unify settings", e);
            reply(player, false, "Not saved, see the server log");
            return;
        }
        boolean onlyOptions = next.choices.equals(ServerUnify.settings().choices);
        use(player.level().getServer(), next, error -> {
            if (error != null) {
                reply(player, false, "Saved, but the reload failed: see the server log");
            } else {
                reply(player, true, onlyOptions ? "Options saved" : RecipeUnifier.summary());
            }
        });
    }

    public static boolean isReloading() {
        return reloading;
    }

    public static void use(MinecraftServer server, UnifySettings settings, Consumer<@Nullable Throwable> done) {
        if (settings.choices.equals(ServerUnify.settings().choices)) {
            ServerUnify.changeOptions(settings);
            server.getPlayerList().getPlayers().forEach(player -> ServerUnify.sync(player, UnifySyncPayload.Open.NO, ""));
            done.accept(null);
            return;
        }
        reloading = true;
        server.reloadResources(server.getPackRepository().getSelectedIds()).whenComplete((ignored, error) -> server.execute(() -> {
            reloading = false;
            if (error != null) {
                AxonUnifyCommon.LOGGER.error("Reload after a Unify change failed", error);
            }
            done.accept(error);
        }));
    }

    private static void reply(ServerPlayer player, boolean success, String message) {
        if (AxonNetwork.canSendToPlayer(player, UnifyResultPayload.TYPE)) {
            AxonNetwork.sendToPlayer(player, new UnifyResultPayload(success, message));
        }
    }
}
