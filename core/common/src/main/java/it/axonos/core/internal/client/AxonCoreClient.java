package it.axonos.core.internal.client;

import it.axonos.core.history.network.HistorySyncPayload;
import it.axonos.core.network.AxonNetwork;
import it.axonos.core.platform.Services;
import net.minecraft.client.Minecraft;


public final class AxonCoreClient {


    public static final String GALLERY_COMMAND = "axonos_gallery";

    private AxonCoreClient() {
    }


    public static void init() {
        AxonNetwork.setClientHandler(HistorySyncPayload.TYPE, AxonCoreClient::onHistory);
    }

    private static void onHistory(HistorySyncPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof HistoryScreen screen) {
            screen.onSync(payload);
        } else if (payload.open()) {
            HistoryScreen screen = new HistoryScreen(null, "");
            minecraft.setScreen(screen);
            screen.onSync(payload);
        }
    }


    public static boolean isGalleryEnabled() {
        return Services.PLATFORM.isDevelopmentEnvironment();
    }


    public static void openGallery() {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.tell(() -> minecraft.setScreen(new ComponentGalleryScreen()));
    }
}
