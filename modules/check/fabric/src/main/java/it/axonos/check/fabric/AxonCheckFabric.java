package it.axonos.check.fabric;

import it.axonos.check.AxonCheckCommon;
import it.axonos.check.server.CheckCommand;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;


public final class AxonCheckFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        AxonCheckCommon.init();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> CheckCommand.register(dispatcher));
    }
}
