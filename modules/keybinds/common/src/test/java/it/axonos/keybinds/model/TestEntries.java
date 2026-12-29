package it.axonos.keybinds.model;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.sdl.SDLScancode;

import java.util.List;

 
final class TestEntries {

    private static int order;

    private TestEntries() {
    }

    static InputConstants.Key key(int glfw) {
        return InputConstants.Type.KEYBOARD.getOrCreate(glfw);
    }

    static KeybindEntry entry(String id, String category, int glfw) {
        return entry(id, category, key(glfw), key(glfw));
    }

    static KeybindEntry entry(String id, String category, InputConstants.Key defaultKey, InputConstants.Key saved) {
        return new KeybindEntry(null, id, id, category, category, defaultKey, saved, order++, List.of(),
            InputConstants.Key::getName);
    }

    static KeybindEntry withModifier(String id, String category, int glfw, int modifier) {
        InputConstants.Key saved = key(glfw);
        return new KeybindEntry(null, id, id, category, category, saved, saved, order++, List.of(key(modifier)),
            InputConstants.Key::getName);
    }

    static KeybindEntry unbound(String id, String category) {
        return entry(id, category, InputConstants.UNKNOWN, InputConstants.UNKNOWN);
    }

    static final int R = SDLScancode.SDL_SCANCODE_R;
    static final int F = SDLScancode.SDL_SCANCODE_F;
    static final int W = SDLScancode.SDL_SCANCODE_W;
}
