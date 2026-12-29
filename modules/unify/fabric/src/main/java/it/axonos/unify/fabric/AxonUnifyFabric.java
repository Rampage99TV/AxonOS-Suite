package it.axonos.unify.fabric;

import it.axonos.unify.AxonUnifyCommon;
import it.axonos.unify.network.UnifySyncPayload;
import it.axonos.unify.server.ServerUnify;
import it.axonos.unify.server.UnifyCommand;
import it.axonos.unify.server.UnifyServerHandler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;


public final class AxonUnifyFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        AxonUnifyCommon.init();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> UnifyCommand.register(dispatcher));
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> ServerUnify.sync(player, UnifySyncPayload.Open.NO, ""));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> UnifyServerHandler.stop());
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(ServerUnify::tick));
    }
}
