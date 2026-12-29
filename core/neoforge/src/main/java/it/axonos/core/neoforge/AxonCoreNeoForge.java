package it.axonos.core.neoforge;

import it.axonos.core.AxonCoreCommon;
import it.axonos.core.history.server.HistoryCommand;
import it.axonos.core.history.server.HistoryServerHandler;
import it.axonos.core.neoforge.network.NeoForgeNetworkHelper;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

 
@Mod(AxonCoreCommon.MOD_ID)
public final class AxonCoreNeoForge {

    public AxonCoreNeoForge(IEventBus modEventBus) {
        AxonCoreCommon.init();
        modEventBus.addListener(NeoForgeNetworkHelper::onRegisterPayloads);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> HistoryCommand.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> HistoryServerHandler.stop());
    }
}
