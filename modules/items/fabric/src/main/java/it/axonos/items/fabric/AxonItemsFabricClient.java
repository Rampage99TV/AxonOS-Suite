package it.axonos.items.fabric;

import it.axonos.items.client.AxonItemsClient;
import it.axonos.items.client.ClientItems;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;


public final class AxonItemsFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        AxonItemsClient.init();
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> AxonItemsClient.addTooltip(stack, lines));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientItems.clear());
    }
}
