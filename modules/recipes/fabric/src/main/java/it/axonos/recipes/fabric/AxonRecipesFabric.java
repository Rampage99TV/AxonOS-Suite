package it.axonos.recipes.fabric;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.registries.BuiltInRegistries;
import it.axonos.recipes.AxonRecipesCommon;
import it.axonos.recipes.server.RecipesCommand;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

 
public final class AxonRecipesFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        AxonRecipesCommon.init();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> RecipesCommand.register(dispatcher));
         
         
        ServerLifecycleEvents.SERVER_STARTING.register(server ->
            BuiltInRegistries.RECIPE_SERIALIZER.forEach(RecipeSynchronization::synchronizeRecipeSerializer));
    }
}
