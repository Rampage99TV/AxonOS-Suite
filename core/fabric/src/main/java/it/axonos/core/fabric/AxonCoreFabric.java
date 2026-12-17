package it.axonos.core.fabric;

import it.axonos.core.AxonCoreCommon;
import net.fabricmc.api.ModInitializer;

 
public final class AxonCoreFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        AxonCoreCommon.init();
    }
}
