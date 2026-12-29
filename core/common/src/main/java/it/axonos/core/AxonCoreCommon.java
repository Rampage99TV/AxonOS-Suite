package it.axonos.core;

import com.mojang.logging.LogUtils;
import it.axonos.core.history.network.HistoryRequestPayload;
import it.axonos.core.history.network.HistorySyncPayload;
import it.axonos.core.history.server.HistoryServerHandler;
import it.axonos.core.network.AxonNetwork;
import it.axonos.core.platform.Services;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;


public final class AxonCoreCommon {

    public static final String MOD_ID = "axonos_core";
    public static final String MOD_NAME = "AxonOS Core";
    public static final Logger LOGGER = LogUtils.getLogger();

    private AxonCoreCommon() {
    }


    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }


    public static void init() {
        LOGGER.info("{} initializing on {} ({} environment, {} side, {} mods loaded)",
            MOD_NAME,
            Services.PLATFORM.getPlatformName(),
            Services.PLATFORM.getEnvironmentName(),
            Services.PLATFORM.isClientSide() ? "client" : "server",
            Services.PLATFORM.getLoadedMods().size());
        AxonNetwork.registerServerbound(HistoryRequestPayload.TYPE, HistoryRequestPayload.STREAM_CODEC, HistoryServerHandler::onRequest);
        AxonNetwork.registerClientbound(HistorySyncPayload.TYPE, HistorySyncPayload.STREAM_CODEC);
    }
}
