package it.axonos.items.fabric;

import it.axonos.items.AxonItemsCommon;
import it.axonos.items.server.ItemsCommand;
import it.axonos.items.server.ServerItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;


public final class AxonItemsFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        AxonItemsCommon.init();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> ItemsCommand.register(dispatcher));
        ServerLifecycleEvents.SERVER_STARTING.register(ServerItems::start);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ServerItems.stop());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ServerItems.sync(handler.player, false, ""));
    }
}
