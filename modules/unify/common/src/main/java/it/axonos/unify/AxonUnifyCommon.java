package it.axonos.unify;

import com.mojang.logging.LogUtils;
import it.axonos.core.history.AxonHistory;
import it.axonos.core.network.AxonNetwork;
import it.axonos.core.platform.Services;
import it.axonos.unify.network.UnifyApplyPayload;
import it.axonos.unify.network.UnifyResultPayload;
import it.axonos.unify.network.UnifySyncPayload;
import it.axonos.unify.server.UnifyHistory;
import it.axonos.unify.server.UnifyServerHandler;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;


public final class AxonUnifyCommon {

    public static final String MOD_ID = "axonos_unify";
    public static final String MOD_NAME = "AxonOS Unify";
    public static final Logger LOGGER = LogUtils.getLogger();

    private AxonUnifyCommon() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void init() {
        LOGGER.info("{} initializing on {} (config: {})", MOD_NAME, Services.PLATFORM.getPlatformName(),
            Services.PLATFORM.getModuleConfigDir("unify"));
        AxonHistory.pack().register(new UnifyHistory());
        AxonNetwork.registerServerbound(UnifyApplyPayload.TYPE, UnifyApplyPayload.STREAM_CODEC, UnifyServerHandler::onApply);
        AxonNetwork.registerClientbound(UnifySyncPayload.TYPE, UnifySyncPayload.STREAM_CODEC);
        AxonNetwork.registerClientbound(UnifyResultPayload.TYPE, UnifyResultPayload.STREAM_CODEC);
    }
}
