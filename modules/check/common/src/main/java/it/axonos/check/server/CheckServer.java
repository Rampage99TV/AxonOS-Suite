package it.axonos.check.server;

import it.axonos.check.AxonCheckCommon;
import it.axonos.check.analysis.Finding;
import it.axonos.check.network.CheckIgnoredPayload;
import it.axonos.check.network.CheckReportPayload;
import it.axonos.check.network.CheckRequestPayload;
import it.axonos.core.history.AxonHistory;
import it.axonos.core.history.HistoryNote;
import it.axonos.core.network.AxonNetwork;
import net.minecraft.util.Util;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.Permissions;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;


public final class CheckServer {

    public static final Permission PERMISSION = Permissions.COMMANDS_GAMEMASTER;
    private static final int CHUNK = 200;

    private static CompletableFuture<List<Finding>> running = CompletableFuture.completedFuture(List.of());

    private CheckServer() {
    }

    public static void open(ServerPlayer player) {
        sendIgnored(player, true, "");
    }

    public static CompletableFuture<List<Finding>> run(MinecraftServer server) {
        if (running.isDone()) {
            long started = Util.getMillis();
            PackScanner scanner = new PackScanner(server, CheckStorage.ignored());
            running = CompletableFuture.supplyAsync(scanner::scan, Util.backgroundExecutor()).thenApply(findings -> {
                AxonCheckCommon.LOGGER.info("{}: {} findings in {} ms", AxonCheckCommon.MOD_NAME, findings.size(), Util.getMillis() - started);
                try {
                    CheckStorage.writeReport(findings);
                } catch (IOException e) {
                    AxonCheckCommon.LOGGER.error("Cannot write {}", CheckStorage.reportFile(), e);
                }
                return findings;
            });
        }
        return running;
    }

    public static void onRequest(CheckRequestPayload payload, ServerPlayer player) {
        if (!player.permissions().hasPermission(PERMISSION)) {
            sendIgnored(player, false, "You need operator permission to check the pack");
            return;
        }
        if (payload.action() == CheckRequestPayload.Action.RUN) {
            runFor(player);
            return;
        }
        try {
            boolean ignore = payload.action() == CheckRequestPayload.Action.IGNORE;
            HistoryNote note = HistoryNote.of(ignore ? HistoryNote.Action.IGNORED : HistoryNote.Action.RESTORED, payload.key(), "minecraft:spyglass");
            AxonHistory.track(CheckHistory.MODULE, player, note, () -> CheckStorage.setIgnored(payload.key(), ignore));
            sendIgnored(player, false, "");
            runFor(player);
        } catch (IOException e) {
            AxonCheckCommon.LOGGER.error("Cannot save the ignored findings", e);
            sendIgnored(player, false, "Not saved, see the server log");
        }
    }

    private static void runFor(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        UUID id = player.getUUID();
        running.handle((findings, error) -> null).thenComposeAsync(ready -> run(server), server).whenCompleteAsync((findings, error) -> {
            ServerPlayer target = server.getPlayerList().getPlayer(id);
            if (target == null) {
                return;
            }
            if (error != null) {
                AxonCheckCommon.LOGGER.error("The check failed", error);
                sendIgnored(target, false, "The check failed, see the server log");
            } else {
                sendReport(target, findings);
            }
        }, server);
    }

    private static void sendReport(ServerPlayer player, List<Finding> findings) {
        for (int start = 0; start == 0 || start < findings.size(); start += CHUNK) {
            int end = Math.min(findings.size(), start + CHUNK);
            AxonNetwork.sendToPlayer(player, new CheckReportPayload(start == 0, end == findings.size(), findings.subList(start, end)));
        }
    }

    static void sendIgnoredToAll(MinecraftServer server) {
        server.getPlayerList().getPlayers().stream()
            .filter(player -> player.permissions().hasPermission(PERMISSION) && AxonNetwork.canSendToPlayer(player, CheckIgnoredPayload.TYPE))
            .forEach(player -> sendIgnored(player, false, ""));
    }

    private static void sendIgnored(ServerPlayer player, boolean open, String error) {
        AxonNetwork.sendToPlayer(player, new CheckIgnoredPayload(open, List.copyOf(CheckStorage.ignored()), error));
    }
}
