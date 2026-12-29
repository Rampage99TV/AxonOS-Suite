package it.axonos.core.neoforge;

import it.axonos.core.AxonCoreCommon;
import it.axonos.core.internal.client.AxonCoreClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;


@Mod(value = AxonCoreCommon.MOD_ID, dist = Dist.CLIENT)
public final class AxonCoreNeoForgeClient {

    public AxonCoreNeoForgeClient() {
        AxonCoreClient.init();
    }
}
