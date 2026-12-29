package it.axonos.core.fabric;

import it.axonos.core.internal.client.AxonCoreClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;


public final class AxonCoreFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        AxonCoreClient.init();
        if (AxonCoreClient.isGalleryEnabled()) {
            ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> dispatcher.register(
                ClientCommandManager.literal(AxonCoreClient.GALLERY_COMMAND).executes(context -> {
                    AxonCoreClient.openGallery();
                    return 1;
                })));
        }
    }
}
