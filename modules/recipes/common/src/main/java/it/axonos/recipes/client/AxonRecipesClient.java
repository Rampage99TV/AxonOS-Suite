package it.axonos.recipes.client;

import it.axonos.core.util.AxonRegistryHelper;
import com.google.gson.JsonParser;
import it.axonos.core.network.AxonNetwork;
import it.axonos.recipes.AxonRecipesCommon;
import it.axonos.recipes.client.screen.RecipeEditorScreen;
import it.axonos.recipes.data.CustomRecipeEntry;
import it.axonos.recipes.network.RecipeActionPayload;
import it.axonos.recipes.network.RecipeJsonPayload;
import it.axonos.recipes.network.RecipeSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;


public final class AxonRecipesClient {

    private static final Map<ResourceLocation, CustomRecipeEntry> CUSTOM = new LinkedHashMap<>();
    private static final Set<ResourceLocation> DISABLED = new TreeSet<>();

    private AxonRecipesClient() {
    }


    public static void init() {
        AxonNetwork.setClientHandler(RecipeSyncPayload.TYPE, AxonRecipesClient::onSync);
        AxonNetwork.setClientHandler(RecipeJsonPayload.TYPE, payload -> {
            if (Minecraft.getInstance().screen instanceof RecipeServerListener screen) {
                screen.onRecipeJson(payload.recipeId(), payload.json(), payload.error());
            }
        });
    }


    public static Map<ResourceLocation, CustomRecipeEntry> customEntries() {
        return Collections.unmodifiableMap(CUSTOM);
    }


    public static Set<ResourceLocation> disabledIds() {
        return Collections.unmodifiableSet(DISABLED);
    }


    public static void send(RecipeActionPayload payload) {
        AxonNetwork.sendToServer(payload);
    }

    private static void onSync(RecipeSyncPayload payload) {
        CUSTOM.clear();
        for (String json : payload.customEntries()) {
            try {
                CustomRecipeEntry entry = CustomRecipeEntry.fromJson(JsonParser.parseString(json));
                if (entry.parsedId() != null) {
                    CUSTOM.put(entry.parsedId(), entry);
                }
            } catch (RuntimeException e) {
                AxonRecipesCommon.LOGGER.warn("Ignoring malformed custom recipe from server: {}", e.getMessage());
            }
        }
        DISABLED.clear();
        for (String id : payload.disabledIds()) {
            ResourceLocation rl = AxonRegistryHelper.parseId(id);
            if (rl != null) {
                DISABLED.add(rl);
            }
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof RecipeServerListener screen) {
            screen.onServerSync(payload.success(), payload.message());
        } else if (payload.openEditor()) {
            minecraft.setScreen(RecipeEditorScreen.open(minecraft.screen, payload.focus()));
        }
    }
}
