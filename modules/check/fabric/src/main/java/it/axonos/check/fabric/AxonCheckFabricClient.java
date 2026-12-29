package it.axonos.check.fabric;

import it.axonos.check.client.AxonCheckClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;


public final class AxonCheckFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        AxonCheckClient.init();
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> AxonCheckClient.clear());
    }
}
