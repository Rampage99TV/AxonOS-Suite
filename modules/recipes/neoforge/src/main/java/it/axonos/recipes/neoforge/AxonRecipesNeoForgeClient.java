package it.axonos.recipes.neoforge;

import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.world.item.crafting.RecipeHolder;
import it.axonos.recipes.client.ClientRecipes;
import it.axonos.recipes.AxonRecipesCommon;
import it.axonos.recipes.client.AxonRecipesClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

 
@Mod(value = AxonRecipesCommon.MOD_ID, dist = Dist.CLIENT)
public final class AxonRecipesNeoForgeClient {

    public AxonRecipesNeoForgeClient() {
        AxonRecipesClient.init();
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ScreenEvent.MouseButtonPressed.Pre event) -> {
            if (it.axonos.recipes.client.preview.ViewerEditScreen.clickHoveredPencil(event.getMouseX(), event.getMouseY(), event.getButton())) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((RecipesReceivedEvent event) -> {
            java.util.List<RecipeHolder<?>> recipes = java.util.List.copyOf(event.getRecipeMap().values());
            ClientRecipes.setSyncedSource(() -> recipes);
        });
    }
}
