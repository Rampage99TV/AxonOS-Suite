package it.axonos.stages.neoforge;

import it.axonos.stages.AxonStagesCommon;
import it.axonos.stages.client.ClientStages;
import it.axonos.stages.server.ServerStages;
import it.axonos.stages.server.StagesCommand;
import it.axonos.stages.server.WaitingMachines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;


@Mod(AxonStagesCommon.MOD_ID)
public final class AxonStagesNeoForge {

    public AxonStagesNeoForge(IEventBus modEventBus) {
        AxonStagesCommon.init();
        WaitingMachines.setLoaderInventory(MachineInventories::refresh);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> StagesCommand.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) -> ServerStages.start(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> ServerStages.stop());
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                ServerStages.sync(player, false);
            }
        });
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> event.sendRecipes(BuiltInRegistries.RECIPE_TYPE));
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> {
            ServerStages.relink();
            ClientStages.index().clearCache();
        });
    }
}
