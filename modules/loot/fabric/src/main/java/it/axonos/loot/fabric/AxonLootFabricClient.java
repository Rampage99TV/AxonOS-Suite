package it.axonos.loot.fabric;

import it.axonos.loot.client.AxonLootClient;
import net.fabricmc.api.ClientModInitializer;

 
public final class AxonLootFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        AxonLootClient.init();
    }
}
