package it.axonos.stages.api;

import it.axonos.stages.StageLocks;
import it.axonos.stages.model.StageDefinition;
import it.axonos.stages.server.ServerStages;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Collection;


public final class AxonStagesApi {

    private AxonStagesApi() {
    }

    public static boolean has(Player player, String stageId) {
        StageDefinition stage = StageLocks.index(player).stage(stageId);
        return stage != null && StageLocks.has(player, stage);
    }

    public static boolean grant(ServerPlayer player, String stageId) {
        StageDefinition stage = ServerStages.index().stage(stageId);
        return stage != null && ServerStages.grant(player.getUUID(), stage);
    }

    public static boolean revoke(ServerPlayer player, String stageId) {
        StageDefinition stage = ServerStages.index().stage(stageId);
        return stage != null && ServerStages.revoke(player.getUUID(), stage);
    }

    public static Collection<String> unlocked(ServerPlayer player) {
        return ServerStages.unlocked(player.getUUID());
    }
}
