package it.axonos.core.neoforge;

import it.axonos.core.AxonCoreCommon;
import it.axonos.core.neoforge.network.NeoForgeNetworkHelper;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

 
@Mod(AxonCoreCommon.MOD_ID)
public final class AxonCoreNeoForge {

    public AxonCoreNeoForge(IEventBus modEventBus) {
        AxonCoreCommon.init();
        modEventBus.addListener(NeoForgeNetworkHelper::onRegisterPayloads);
    }
}
