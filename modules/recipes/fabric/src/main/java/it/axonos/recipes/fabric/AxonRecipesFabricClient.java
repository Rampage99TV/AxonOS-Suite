package it.axonos.recipes.fabric;

import net.fabricmc.fabric.api.recipe.v1.FabricRecipeAccess;
import net.minecraft.client.Minecraft;
import it.axonos.recipes.client.ClientRecipes;
import it.axonos.recipes.client.AxonRecipesClient;
import net.fabricmc.api.ClientModInitializer;

 
public final class AxonRecipesFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        AxonRecipesClient.init();
        ClientRecipes.setSyncedSource(() -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level != null && minecraft.level.recipeAccess() instanceof FabricRecipeAccess access) {
                return access.getSynchronizedRecipes().recipes();
            }
            return java.util.List.of();
        });
    }
}
