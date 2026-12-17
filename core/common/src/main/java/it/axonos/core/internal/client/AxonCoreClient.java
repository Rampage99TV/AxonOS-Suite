package it.axonos.core.internal.client;

import it.axonos.core.platform.Services;
import net.minecraft.client.Minecraft;


public final class AxonCoreClient {


    public static final String GALLERY_COMMAND = "axonos_gallery";

    private AxonCoreClient() {
    }


    public static boolean isGalleryEnabled() {
        return Services.PLATFORM.isDevelopmentEnvironment();
    }


    public static void openGallery() {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.tell(() -> minecraft.setScreen(new ComponentGalleryScreen()));
    }
}
