package it.axonos.items;

import com.mojang.logging.LogUtils;
import it.axonos.core.history.AxonHistory;
import it.axonos.core.network.AxonNetwork;
import it.axonos.core.platform.Services;
import it.axonos.items.network.ItemsEditPayload;
import it.axonos.items.network.ItemsMessagePayload;
import it.axonos.items.network.ItemsSyncPayload;
import it.axonos.items.server.ItemsHistory;
import it.axonos.items.server.ItemsServerHandler;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;


public final class AxonItemsCommon {

    public static final String MOD_ID = "axonos_items";
    public static final String MOD_NAME = "AxonOS Items";
    public static final Logger LOGGER = LogUtils.getLogger();

    private AxonItemsCommon() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void init() {
        LOGGER.info("{} initializing on {} (config: {})", MOD_NAME, Services.PLATFORM.getPlatformName(),
            Services.PLATFORM.getModuleConfigDir("items"));
        AxonHistory.pack().register(new ItemsHistory());
        AxonNetwork.registerServerbound(ItemsEditPayload.TYPE, ItemsEditPayload.STREAM_CODEC, ItemsServerHandler::onEdit);
        AxonNetwork.registerClientbound(ItemsSyncPayload.TYPE, ItemsSyncPayload.STREAM_CODEC);
        AxonNetwork.registerClientbound(ItemsMessagePayload.TYPE, ItemsMessagePayload.STREAM_CODEC);
    }
}
