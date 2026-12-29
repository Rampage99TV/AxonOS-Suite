package it.axonos.keybinds.fabric;

import it.axonos.keybinds.AxonKeybindsCommon;
import it.axonos.keybinds.client.AxonKeybindsClient;
import it.axonos.keybinds.external.ExternalKeybinds;
import it.axonos.keybinds.fabric.compat.G4mespeedKeybindSource;
import it.axonos.keybinds.fabric.compat.MaLiLibKeybindSource;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;

 
public final class AxonKeybindsFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        AxonKeybindsCommon.init();
        KeyMapping.Category.register(AxonKeybindsClient.CATEGORY.id());
        KeyMappingHelper.registerKeyMapping(AxonKeybindsClient.OPEN_SCREEN);
        ClientTickEvents.END_CLIENT_TICK.register(AxonKeybindsClient::onClientTick);
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> AxonKeybindsCommon.onClientStarted());
        registerExternalSources();
    }

    private static void registerExternalSources() {
        FabricLoader.getInstance().getModContainer(G4mespeedKeybindSource.MOD_ID).ifPresent(mod ->
            ExternalKeybinds.register(new G4mespeedKeybindSource(mod.getMetadata().getName())));
        FabricLoader.getInstance().getModContainer(MaLiLibKeybindSource.MOD_ID).ifPresent(mod ->
            ExternalKeybinds.register(new MaLiLibKeybindSource(mod.getMetadata().getName())));
    }
}
