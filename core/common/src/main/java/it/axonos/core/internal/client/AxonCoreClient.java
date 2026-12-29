package it.axonos.core.internal.client;

import it.axonos.core.history.network.HistorySyncPayload;
import it.axonos.core.network.AxonNetwork;
import net.minecraft.client.Minecraft;


public final class AxonCoreClient {

    private AxonCoreClient() {
    }

    public static void init() {
        AxonNetwork.setClientHandler(HistorySyncPayload.TYPE, AxonCoreClient::onHistory);
    }

    private static void onHistory(HistorySyncPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.screen() instanceof HistoryScreen screen) {
            screen.onSync(payload);
        } else if (payload.open()) {
            HistoryScreen screen = new HistoryScreen(null, "");
            minecraft.gui.setScreen(screen);
            screen.onSync(payload);
        }
    }
}
