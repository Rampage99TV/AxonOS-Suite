package it.axonos.stages.server;

import it.axonos.core.history.AxonHistory;
import it.axonos.core.history.HistoryBook;
import it.axonos.core.history.HistoryNote;
import it.axonos.core.network.AxonNetwork;
import it.axonos.stages.AxonStagesCommon;
import it.axonos.stages.model.Selector;
import it.axonos.stages.model.StageDefinition;
import it.axonos.stages.network.StageEditPayload;
import it.axonos.stages.network.StageResultPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.Permissions;

import java.io.IOException;
import java.util.List;


public final class StageServerHandler {

    public static final Permission PERMISSION = Permissions.COMMANDS_GAMEMASTER;

    private StageServerHandler() {
    }

    public static boolean canEdit(ServerPlayer player) {
        return player.permissions().hasPermission(PERMISSION);
    }

    public static void onEdit(StageEditPayload payload, ServerPlayer player) {
        if (!canEdit(player)) {
            reply(player, false, payload.stageId(), "You need operator permission to edit stages");
            return;
        }
        String id = payload.stageId();
        if (!StageDefinition.isValidId(id)) {
            reply(player, false, id, "Invalid stage id");
            return;
        }
        try {
            String message = switch (payload.action()) {
                case SAVE -> {
                    StageDefinition stage = StageDefinition.fromJson(payload.data());
                    stage.id = id;
                    stage.requires.remove(id);
                    track(player, HistoryNote.Action.SAVED, stage, () -> StageStorage.save(stage));
                    yield "Saved " + stage.displayName();
                }
                case DELETE -> {
                    StageDefinition known = ServerStages.index().stage(id);
                    track(player, HistoryNote.Action.DELETED, known == null ? new StageDefinition() : known, () -> StageStorage.delete(id));
                    yield "Deleted " + id;
                }
                case TOGGLE_RECIPE -> toggleRecipe(player, id, payload.data());
            };
            ServerStages.reload();
            reply(player, true, id, message);
        } catch (IOException | RuntimeException e) {
            AxonStagesCommon.LOGGER.error("Cannot apply {} to stage {}", payload.action(), id, e);
            reply(player, false, id, "Not saved, see the server log");
        }
    }

    private static String toggleRecipe(ServerPlayer player, String stageId, String entry) throws IOException {
        StageDefinition known = ServerStages.index().stage(stageId);
        boolean excluded = entry.startsWith("!");
        boolean cleared = entry.startsWith("~");
        Selector target = Selector.parse(excluded || cleared ? entry.substring(1) : entry);
        if (known == null || target == null) {
            throw new IllegalArgumentException("Unknown stage or recipe: " + stageId + ", " + entry);
        }
        StageDefinition stage = known.copy();
        boolean wasLocked = stage.locks.recipes.contains(target.toString());
        stage.locks.recipes.removeAll(List.of(target.toString(), "!" + target));
        if (!cleared) {
            stage.locks.recipes.add((excluded ? "!" : "") + target);
        }
        track(player, HistoryNote.Action.CHANGED, stage, () -> StageStorage.save(stage));
        return (excluded || cleared && wasLocked ? "Unlocked in " : "Locked in ") + stage.displayName();
    }

    private static void track(ServerPlayer player, HistoryNote.Action action, StageDefinition stage, HistoryBook.Edit edit) throws IOException {
        AxonHistory.track(StagesHistory.MODULE, player, HistoryNote.of(action, stage.displayName(), stage.icon), edit);
    }

    private static void reply(ServerPlayer player, boolean success, String stageId, String message) {
        if (AxonNetwork.canSendToPlayer(player, StageResultPayload.TYPE)) {
            AxonNetwork.sendToPlayer(player, new StageResultPayload(success, stageId, message));
        }
    }
}
