package it.axonos.core.fabric;

import it.axonos.core.AxonCoreCommon;
import it.axonos.core.history.server.HistoryCommand;
import it.axonos.core.history.server.HistoryServerHandler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

 
public final class AxonCoreFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        AxonCoreCommon.init();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> HistoryCommand.register(dispatcher));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> HistoryServerHandler.stop());
    }
}
