package it.axonos.unify.fabric;

import it.axonos.unify.client.AxonUnifyClient;
import it.axonos.unify.client.ClientUnify;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;


public final class AxonUnifyFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        AxonUnifyClient.init();
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientUnify.clear());
    }
}
