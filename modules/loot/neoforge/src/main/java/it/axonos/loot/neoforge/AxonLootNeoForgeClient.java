package it.axonos.loot.neoforge;

import it.axonos.loot.AxonLootCommon;
import it.axonos.loot.client.AxonLootClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

 
@Mod(value = AxonLootCommon.MOD_ID, dist = Dist.CLIENT)
public final class AxonLootNeoForgeClient {

    public AxonLootNeoForgeClient() {
        AxonLootClient.init();
    }
}
