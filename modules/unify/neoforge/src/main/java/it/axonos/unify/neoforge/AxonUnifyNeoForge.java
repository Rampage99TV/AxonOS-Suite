package it.axonos.unify.neoforge;

import it.axonos.unify.AxonUnifyCommon;
import it.axonos.unify.network.UnifySyncPayload;
import it.axonos.unify.server.ServerUnify;
import it.axonos.unify.server.UnifyCommand;
import it.axonos.unify.server.UnifyServerHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;


@Mod(AxonUnifyCommon.MOD_ID)
public final class AxonUnifyNeoForge {

    public AxonUnifyNeoForge(IEventBus modEventBus) {
        AxonUnifyCommon.init();
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> UnifyCommand.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) ->
            event.getRelevantPlayers().forEach(player -> ServerUnify.sync(player, UnifySyncPayload.Open.NO, "")));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> UnifyServerHandler.stop());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) ->
            event.getServer().getPlayerList().getPlayers().forEach(ServerUnify::tick));
    }
}
