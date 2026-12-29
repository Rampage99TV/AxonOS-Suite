package it.axonos.stages;

import com.mojang.logging.LogUtils;
import it.axonos.core.history.AxonHistory;
import it.axonos.core.network.AxonNetwork;
import it.axonos.core.platform.Services;
import it.axonos.stages.network.StageEditPayload;
import it.axonos.stages.network.StageProgressPayload;
import it.axonos.stages.network.StageResultPayload;
import it.axonos.stages.network.StageSyncPayload;
import it.axonos.stages.server.StageServerHandler;
import it.axonos.stages.server.StagesHistory;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;


public final class AxonStagesCommon {

    public static final String MOD_ID = "axonos_stages";
    public static final String MOD_NAME = "AxonOS Stages";
    public static final Logger LOGGER = LogUtils.getLogger();

    private AxonStagesCommon() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void init() {
        LOGGER.info("{} initializing on {} (config: {})", MOD_NAME, Services.PLATFORM.getPlatformName(),
            Services.PLATFORM.getModuleConfigDir("stages"));
        AxonHistory.pack().register(new StagesHistory());
        AxonNetwork.registerServerbound(StageEditPayload.TYPE, StageEditPayload.STREAM_CODEC, StageServerHandler::onEdit);
        AxonNetwork.registerClientbound(StageSyncPayload.TYPE, StageSyncPayload.STREAM_CODEC);
        AxonNetwork.registerClientbound(StageProgressPayload.TYPE, StageProgressPayload.STREAM_CODEC);
        AxonNetwork.registerClientbound(StageResultPayload.TYPE, StageResultPayload.STREAM_CODEC);
    }
}
