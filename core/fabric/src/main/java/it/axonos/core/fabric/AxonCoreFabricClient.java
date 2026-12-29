package it.axonos.core.fabric;

import it.axonos.core.internal.client.AxonCoreClient;
import net.fabricmc.api.ClientModInitializer;


public final class AxonCoreFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        AxonCoreClient.init();
    }
}
