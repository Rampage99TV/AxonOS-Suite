package it.axonos.recipes;

import com.mojang.logging.LogUtils;
import it.axonos.core.history.AxonHistory;
import it.axonos.core.network.AxonNetwork;
import it.axonos.core.platform.Services;
import it.axonos.recipes.network.RecipeActionPayload;
import it.axonos.recipes.network.RecipeJsonPayload;
import it.axonos.recipes.network.RecipeSyncPayload;
import it.axonos.recipes.server.RecipeServerHandler;
import it.axonos.recipes.server.RecipesHistory;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;


public final class AxonRecipesCommon {

    public static final String MOD_ID = "axonos_recipes";
    public static final String MOD_NAME = "AxonOS Recipes";
    public static final Logger LOGGER = LogUtils.getLogger();

    private AxonRecipesCommon() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }


    public static void init() {
        LOGGER.info("{} initializing on {} (config: {})",
            MOD_NAME,
            Services.PLATFORM.getPlatformName(),
            Services.PLATFORM.getModuleConfigDir("recipes"));

        AxonHistory.pack().register(new RecipesHistory());
        AxonNetwork.registerServerbound(RecipeActionPayload.TYPE, RecipeActionPayload.STREAM_CODEC, RecipeServerHandler::handle);
        AxonNetwork.registerClientbound(RecipeSyncPayload.TYPE, RecipeSyncPayload.STREAM_CODEC);
        AxonNetwork.registerClientbound(RecipeJsonPayload.TYPE, RecipeJsonPayload.STREAM_CODEC);
    }
}
