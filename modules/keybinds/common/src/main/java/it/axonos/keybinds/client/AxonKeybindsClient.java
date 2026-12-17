package it.axonos.keybinds.client;

import com.mojang.blaze3d.platform.InputConstants;
import it.axonos.core.platform.Services;
import it.axonos.keybinds.client.gui.AxonKeybindsScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.sdl.SDLScancode;

 
public final class AxonKeybindsClient {

     
    public static final KeyMapping.Category CATEGORY =
        new KeyMapping.Category(Identifier.fromNamespaceAndPath("axonos_keybinds", "main"));

     
    public static final KeyMapping OPEN_SCREEN = new KeyMapping("key.axonos_keybinds.open", InputConstants.Type.KEYBOARD,
        Services.PLATFORM.isDevelopmentEnvironment() ? SDLScancode.SDL_SCANCODE_K : InputConstants.UNKNOWN.getValue(), CATEGORY);

     
    private static boolean bypassNextRedirect;

    private AxonKeybindsClient() {
    }

     
    public static @Nullable Screen redirectScreen(@Nullable Screen next, @Nullable Screen current) {
        if (!(next instanceof KeyBindsScreen)) {
            return next;
        }
        if (bypassNextRedirect) {
            bypassNextRedirect = false;
            return next;
        }
        try {
            if (!KeybindSettings.get().replaceVanillaScreen || Minecraft.getInstance().hasShiftDown()) {
                return next;
            }
            return new AxonKeybindsScreen(current);
        } catch (RuntimeException e) {
             
            it.axonos.keybinds.AxonKeybindsCommon.LOGGER.error("Could not open AxonOS Keybinds, using the vanilla screen", e);
            return next;
        }
    }

     
    public static void openVanillaScreen(Minecraft minecraft, @Nullable Screen parent) {
        bypassNextRedirect = true;
        minecraft.gui.setScreen(new KeyBindsScreen(parent, minecraft.options));
    }

     
    public static void onClientTick(Minecraft minecraft) {
        while (OPEN_SCREEN.consumeClick()) {
            if (minecraft.gui.screen() == null) {
                openScreen(minecraft);
            }
        }
    }

     
    public static void openScreen(Minecraft minecraft) {
        minecraft.gui.setScreen(new AxonKeybindsScreen(minecraft.gui.screen()));
    }
}
