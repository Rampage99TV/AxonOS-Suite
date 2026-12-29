package it.axonos.recipes.fabric;

import it.axonos.recipes.AxonRecipesCommon;
import it.axonos.recipes.server.RecipesCommand;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;


public final class AxonRecipesFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        AxonRecipesCommon.init();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> RecipesCommand.register(dispatcher));
    }
}
