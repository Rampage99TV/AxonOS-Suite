package it.axonos.stages.neoforge;

import it.axonos.stages.AxonStagesCommon;
import it.axonos.stages.client.AxonStagesClient;
import it.axonos.stages.client.ClientStages;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;


@Mod(value = AxonStagesCommon.MOD_ID, dist = Dist.CLIENT)
public final class AxonStagesNeoForgeClient {

    public AxonStagesNeoForgeClient() {
        AxonStagesClient.init();
        NeoForge.EVENT_BUS.addListener((ItemTooltipEvent event) -> AxonStagesClient.addTooltip(event.getItemStack(), event.getToolTip()));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientStages.clear());
    }
}
