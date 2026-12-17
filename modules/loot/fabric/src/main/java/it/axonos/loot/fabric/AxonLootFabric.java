package it.axonos.loot.fabric;

import it.axonos.loot.AxonLootCommon;
import it.axonos.loot.platform.LootServices;
import it.axonos.loot.server.LootCommand;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

 
public final class AxonLootFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        AxonLootCommon.init();
        LootServices.PLATFORM.registerLootHooks();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> LootCommand.register(dispatcher));
    }
}
