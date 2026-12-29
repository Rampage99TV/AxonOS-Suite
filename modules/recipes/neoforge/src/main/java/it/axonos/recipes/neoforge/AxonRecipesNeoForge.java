package it.axonos.recipes.neoforge;

import net.neoforged.neoforge.event.ModifyRecipeJsonsEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import it.axonos.recipes.server.RecipeInjector;
import it.axonos.recipes.AxonRecipesCommon;
import it.axonos.recipes.server.RecipesCommand;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

 
@Mod(AxonRecipesCommon.MOD_ID)
public final class AxonRecipesNeoForge {

    public AxonRecipesNeoForge(IEventBus modEventBus) {
        AxonRecipesCommon.init();
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> RecipesCommand.register(event.getDispatcher()));
         
        NeoForge.EVENT_BUS.addListener((ModifyRecipeJsonsEvent event) -> {
            java.util.Map<net.minecraft.resources.Identifier, com.google.gson.JsonElement> jsons = event.getRecipeJsons();
            java.util.Map<net.minecraft.resources.Identifier, com.google.gson.JsonElement> result = RecipeInjector.apply(jsons);
            jsons.clear();
            jsons.putAll(result);
        });
         
         
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> event.sendRecipes(BuiltInRegistries.RECIPE_TYPE));
    }
}
