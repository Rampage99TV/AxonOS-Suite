package it.axonos.loot.neoforge;

import it.axonos.loot.AxonLootCommon;
import it.axonos.loot.platform.LootServices;
import it.axonos.loot.server.LootCommand;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.fml.common.Mod;

 
@Mod(AxonLootCommon.MOD_ID)
public final class AxonLootNeoForge {

    public AxonLootNeoForge(IEventBus modEventBus) {
        AxonLootCommon.init();
        LootServices.PLATFORM.registerLootHooks();
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> LootCommand.register(event.getDispatcher()));
    }
}
