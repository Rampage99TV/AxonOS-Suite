package it.axonos.loot;

import com.mojang.logging.LogUtils;
import it.axonos.core.history.AxonHistory;
import it.axonos.core.platform.Services;
import it.axonos.loot.network.LootNetwork;
import it.axonos.loot.platform.LootServices;
import it.axonos.loot.server.LootHistory;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;


public final class AxonLootCommon {

    public static final String MOD_ID = "axonos_loot";
    public static final String MOD_NAME = "AxonOS Loot";

    public static final String CONFIG_NAME = "loot";
    public static final Logger LOGGER = LogUtils.getLogger();

    private AxonLootCommon() {
    }


    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }


    public static void init() {
        LOGGER.info("{} initializing on {} (config: {})",
            MOD_NAME,
            LootServices.PLATFORM.getPlatformName(),
            Services.PLATFORM.getModuleConfigDir(CONFIG_NAME));
        AxonHistory.pack().register(new LootHistory());
        LootNetwork.register();
    }
}
