package it.axonos.check.neoforge;

import it.axonos.check.AxonCheckCommon;
import it.axonos.check.client.AxonCheckClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;


@Mod(value = AxonCheckCommon.MOD_ID, dist = Dist.CLIENT)
public final class AxonCheckNeoForgeClient {

    public AxonCheckNeoForgeClient() {
        AxonCheckClient.init();
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> AxonCheckClient.clear());
    }
}
