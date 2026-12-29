package it.axonos.core.neoforge;

import it.axonos.core.AxonCoreCommon;
import it.axonos.core.internal.client.AxonCoreClient;
import net.minecraft.commands.Commands;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;


@Mod(value = AxonCoreCommon.MOD_ID, dist = Dist.CLIENT)
public final class AxonCoreNeoForgeClient {

    public AxonCoreNeoForgeClient() {
        AxonCoreClient.init();
        if (AxonCoreClient.isGalleryEnabled()) {
            NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) -> event.getDispatcher().register(
                Commands.literal(AxonCoreClient.GALLERY_COMMAND).executes(context -> {
                    AxonCoreClient.openGallery();
                    return 1;
                })));
        }
    }
}
