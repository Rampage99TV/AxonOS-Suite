package it.axonos.stages.fabric;

import it.axonos.stages.AxonStagesCommon;
import it.axonos.stages.client.ClientStages;
import it.axonos.stages.server.ServerStages;
import it.axonos.stages.server.StagesCommand;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;


public final class AxonStagesFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        AxonStagesCommon.init();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> StagesCommand.register(dispatcher));
        ServerLifecycleEvents.SERVER_STARTING.register(ServerStages::start);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ServerStages.stop());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ServerStages.sync(handler.player, false));
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> {
            ServerStages.relink();
            ClientStages.index().clearCache();
        });
    }
}
