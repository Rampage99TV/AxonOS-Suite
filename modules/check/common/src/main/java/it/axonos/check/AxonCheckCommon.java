package it.axonos.check;

import com.mojang.logging.LogUtils;
import it.axonos.check.network.CheckIgnoredPayload;
import it.axonos.check.network.CheckReportPayload;
import it.axonos.check.network.CheckRequestPayload;
import it.axonos.check.server.CheckHistory;
import it.axonos.check.server.CheckServer;
import it.axonos.core.history.AxonHistory;
import it.axonos.core.network.AxonNetwork;
import it.axonos.core.platform.Services;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;


public final class AxonCheckCommon {

    public static final String MOD_ID = "axonos_check";
    public static final String MOD_NAME = "AxonOS Check";
    public static final Logger LOGGER = LogUtils.getLogger();

    private AxonCheckCommon() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void init() {
        LOGGER.info("{} initializing on {} (config: {})", MOD_NAME, Services.PLATFORM.getPlatformName(),
            Services.PLATFORM.getModuleConfigDir("check"));
        AxonHistory.pack().register(new CheckHistory());
        AxonNetwork.registerServerbound(CheckRequestPayload.TYPE, CheckRequestPayload.STREAM_CODEC, CheckServer::onRequest);
        AxonNetwork.registerClientbound(CheckReportPayload.TYPE, CheckReportPayload.STREAM_CODEC);
        AxonNetwork.registerClientbound(CheckIgnoredPayload.TYPE, CheckIgnoredPayload.STREAM_CODEC);
    }
}
