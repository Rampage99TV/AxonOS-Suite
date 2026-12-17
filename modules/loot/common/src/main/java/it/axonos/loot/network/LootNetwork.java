package it.axonos.loot.network;

import it.axonos.core.network.AxonNetwork;
import it.axonos.loot.server.LootServerHandler;

 
public final class LootNetwork {

    private LootNetwork() {
    }

    public static void register() {
        AxonNetwork.registerClientbound(LootCatalogPayload.TYPE, LootCatalogPayload.STREAM_CODEC);
        AxonNetwork.registerClientbound(TableDetailPayload.TYPE, TableDetailPayload.STREAM_CODEC);
        AxonNetwork.registerClientbound(LootResultPayload.TYPE, LootResultPayload.STREAM_CODEC);
        AxonNetwork.registerServerbound(RequestTableDetailPayload.TYPE, RequestTableDetailPayload.STREAM_CODEC,
            LootServerHandler::onRequestDetail);
        AxonNetwork.registerServerbound(SaveLootEditPayload.TYPE, SaveLootEditPayload.STREAM_CODEC, LootServerHandler::onSave);
    }
}
