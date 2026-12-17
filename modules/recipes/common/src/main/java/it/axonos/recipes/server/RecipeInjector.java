package it.axonos.recipes.server;

import com.google.gson.JsonElement;
import it.axonos.recipes.AxonRecipesCommon;
import it.axonos.recipes.data.CustomRecipeEntry;
import it.axonos.recipes.data.RecipeStorage;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;


public final class RecipeInjector {

    private RecipeInjector() {
    }


    public static Map<ResourceLocation, JsonElement> apply(Map<ResourceLocation, JsonElement> recipes) {
        Map<ResourceLocation, JsonElement> result = new HashMap<>(recipes);
        try {
            int added = 0;
            int overridden = 0;
            for (Map.Entry<ResourceLocation, CustomRecipeEntry> custom : RecipeStorage.loadCustom().entrySet()) {
                if (result.put(custom.getKey(), custom.getValue().toRecipeJson()) == null) {
                    added++;
                } else {
                    overridden++;
                }
            }
            Set<ResourceLocation> disabled = RecipeStorage.loadDisabled();
            int removed = 0;
            for (ResourceLocation id : disabled) {
                if (result.remove(id) != null) {
                    removed++;
                }
            }
            if (added + overridden + removed > 0) {
                AxonRecipesCommon.LOGGER.info("AxonOS Recipes: {} custom recipes added, {} overridden, {} disabled",
                    added, overridden, removed);
            }
        } catch (RuntimeException e) {

            AxonRecipesCommon.LOGGER.error("AxonOS Recipes failed to apply its recipe config; loading datapack recipes only", e);
            return recipes;
        }
        return result;
    }
}
