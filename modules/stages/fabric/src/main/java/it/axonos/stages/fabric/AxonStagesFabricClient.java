package it.axonos.stages.fabric;

import it.axonos.stages.client.AxonStagesClient;
import it.axonos.stages.client.ClientStages;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;


public final class AxonStagesFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        AxonStagesClient.init();
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> AxonStagesClient.addTooltip(stack, lines));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientStages.clear());
    }
}
