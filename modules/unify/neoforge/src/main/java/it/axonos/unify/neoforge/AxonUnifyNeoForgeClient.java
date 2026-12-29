package it.axonos.unify.neoforge;

import it.axonos.unify.AxonUnifyCommon;
import it.axonos.unify.client.AxonUnifyClient;
import it.axonos.unify.client.ClientUnify;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;


@Mod(value = AxonUnifyCommon.MOD_ID, dist = Dist.CLIENT)
public final class AxonUnifyNeoForgeClient {

    public AxonUnifyNeoForgeClient() {
        AxonUnifyClient.init();
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientUnify.clear());
    }
}
