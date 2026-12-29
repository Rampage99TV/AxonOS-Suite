package it.axonos.core.history.server;

import it.axonos.core.AxonCoreCommon;
import it.axonos.core.history.AxonHistory;
import it.axonos.core.history.ConfigHistoryModule;
import it.axonos.core.history.HistoryBook;
import it.axonos.core.history.HistoryRow;
import it.axonos.core.history.HistoryText;
import it.axonos.core.history.network.HistoryRequestPayload;
import it.axonos.core.history.network.HistorySyncPayload;
import it.axonos.core.network.AxonNetwork;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.GameType;

import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;


public final class HistoryServerHandler {

    public static final Permission PERMISSION = Permissions.COMMANDS_GAMEMASTER;

    private static boolean applying;

    private HistoryServerHandler() {
    }

    public static void stop() {
        applying = false;
    }

    public static boolean canUse(ServerPlayer player) {
        return player.permissions().hasPermission(PERMISSION)
            || player.level().getServer().isSingleplayerOwner(player.nameAndId()) && player.gameMode.getGameModeForPlayer() == GameType.CREATIVE;
    }

    public static boolean open(ServerPlayer player) {
        if (!AxonNetwork.canSendToPlayer(player, HistorySyncPayload.TYPE)) {
            return false;
        }
        send(player, true, false, CommonComponents.EMPTY);
        return true;
    }

    private static void send(ServerPlayer player, boolean open, boolean changed, Component message) {
        if (AxonNetwork.canSendToPlayer(player, HistorySyncPayload.TYPE)) {
            List<HistoryRow> rows = canUse(player) ? AxonHistory.pack().entries().stream().map(HistoryRow::of).toList() : List.of();
            AxonNetwork.sendToPlayer(player, new HistorySyncPayload(open, changed, message, rows));
        }
    }

    public static void onRequest(HistoryRequestPayload payload, ServerPlayer player) {
        if (!canUse(player)) {
            send(player, false, false, payload.action() == HistoryRequestPayload.Action.LIST ? CommonComponents.EMPTY : HistoryText.of("no_permission"));
            return;
        }
        if (payload.action() == HistoryRequestPayload.Action.LIST) {
            send(player, false, false, CommonComponents.EMPTY);
            return;
        }
        MinecraftServer server = player.level().getServer();
        UUID id = player.getUUID();
        revert(server, player.getScoreboardName(), payload.entry(), payload.action() == HistoryRequestPayload.Action.UNDO, (changed, message) -> {
            ServerPlayer online = server.getPlayerList().getPlayer(id);
            if (online != null) {
                send(online, false, changed, message);
            }
        });
    }

    public static void revert(MinecraftServer server, String author, long entry, boolean undo, BiConsumer<Boolean, Component> done) {
        if (applying || AxonHistory.pack().modules().stream().anyMatch(ConfigHistoryModule::isBusy)) {
            done.accept(false, HistoryText.of("busy"));
            return;
        }
        HistoryBook.Outcome<ConfigHistoryModule> outcome = AxonHistory.pack().revert(entry, undo);
        ConfigHistoryModule module = outcome.changed();
        if (module == null) {
            done.accept(false, outcome.message());
            return;
        }
        AxonCoreCommon.LOGGER.info("{}: {} (by {})", AxonCoreCommon.MOD_NAME, outcome.message().getString(), author);
        applying = true;
        try {
            module.apply(server, error -> {
                applying = false;
                done.accept(true, error == null ? outcome.message() : HistoryText.of("reload_failed", outcome.message()));
            });
        } catch (RuntimeException e) {
            applying = false;
            AxonCoreCommon.LOGGER.error("Cannot apply the history change of {}", module.id(), e);
            done.accept(true, HistoryText.of("reload_failed", outcome.message()));
        }
    }
}
