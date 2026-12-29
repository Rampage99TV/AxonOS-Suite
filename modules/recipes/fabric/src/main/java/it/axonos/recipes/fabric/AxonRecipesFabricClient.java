package it.axonos.recipes.fabric;

import it.axonos.recipes.client.AxonRecipesClient;
import net.fabricmc.api.ClientModInitializer;


public final class AxonRecipesFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        AxonRecipesClient.init();
    }
}
