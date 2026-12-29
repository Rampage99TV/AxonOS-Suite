package it.axonos.items.neoforge;

import it.axonos.items.AxonItemsCommon;
import it.axonos.items.client.AxonItemsClient;
import it.axonos.items.client.ClientItems;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;


@Mod(value = AxonItemsCommon.MOD_ID, dist = Dist.CLIENT)
public final class AxonItemsNeoForgeClient {

    public AxonItemsNeoForgeClient() {
        AxonItemsClient.init();
        NeoForge.EVENT_BUS.addListener((ItemTooltipEvent event) -> AxonItemsClient.addTooltip(event.getItemStack(), event.getToolTip()));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientItems.clear());
    }
}
