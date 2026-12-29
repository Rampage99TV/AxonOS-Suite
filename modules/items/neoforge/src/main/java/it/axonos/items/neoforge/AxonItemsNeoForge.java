package it.axonos.items.neoforge;

import it.axonos.items.AxonItemsCommon;
import it.axonos.items.server.ItemsCommand;
import it.axonos.items.server.ServerItems;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;


@Mod(AxonItemsCommon.MOD_ID)
public final class AxonItemsNeoForge {

    public AxonItemsNeoForge(IEventBus modEventBus) {
        AxonItemsCommon.init();
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> ItemsCommand.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) -> ServerItems.start(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> ServerItems.stop());
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                ServerItems.sync(player, false, "");
            }
        });
    }
}
