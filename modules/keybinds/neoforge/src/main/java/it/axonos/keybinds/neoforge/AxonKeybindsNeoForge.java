package it.axonos.keybinds.neoforge;

import it.axonos.keybinds.AxonKeybindsCommon;
import it.axonos.keybinds.client.AxonKeybindsClient;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

 
@Mod(value = AxonKeybindsCommon.MOD_ID, dist = Dist.CLIENT)
public final class AxonKeybindsNeoForge {

    public AxonKeybindsNeoForge(IEventBus modEventBus) {
        if (!FMLEnvironment.getDist().isClient()) {
            return;
        }
        AxonKeybindsCommon.init();
        modEventBus.addListener((RegisterKeyMappingsEvent event) -> {
            event.registerCategory(AxonKeybindsClient.CATEGORY);
            event.register(AxonKeybindsClient.OPEN_SCREEN);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
             
            AxonKeybindsCommon.onClientStarted();
            AxonKeybindsClient.onClientTick(Minecraft.getInstance());
        });
    }
}
