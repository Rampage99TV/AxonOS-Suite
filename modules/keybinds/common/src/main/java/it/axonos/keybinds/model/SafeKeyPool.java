package it.axonos.keybinds.model;

import org.lwjgl.sdl.SDLScancode;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

 
public final class SafeKeyPool {

    private static final int[] CODES = {
         
        InputConstants.KEY_R, InputConstants.KEY_F, InputConstants.KEY_G, InputConstants.KEY_H, InputConstants.KEY_Z, InputConstants.KEY_X,
        InputConstants.KEY_C, InputConstants.KEY_V, InputConstants.KEY_B, InputConstants.KEY_N, InputConstants.KEY_M, InputConstants.KEY_J,
        InputConstants.KEY_K, InputConstants.KEY_U, InputConstants.KEY_I, InputConstants.KEY_O, InputConstants.KEY_P, InputConstants.KEY_Y,
        InputConstants.KEY_L, InputConstants.KEY_T,
         
        InputConstants.KEY_APOSTROPHE, InputConstants.KEY_SEMICOLON, InputConstants.KEY_COMMA, InputConstants.KEY_PERIOD,
        InputConstants.KEY_SLASH, InputConstants.KEY_LBRACKET, InputConstants.KEY_RBRACKET, InputConstants.KEY_BACKSLASH,
        InputConstants.KEY_MINUS, InputConstants.KEY_EQUALS, InputConstants.KEY_GRAVE,
         
        InputConstants.KEY_NUMPAD0, InputConstants.KEY_NUMPAD1, InputConstants.KEY_NUMPAD2, InputConstants.KEY_NUMPAD3, InputConstants.KEY_NUMPAD4,
        InputConstants.KEY_NUMPAD5, InputConstants.KEY_NUMPAD6, InputConstants.KEY_NUMPAD7, InputConstants.KEY_NUMPAD8, InputConstants.KEY_NUMPAD9,
        SDLScancode.SDL_SCANCODE_KP_PERIOD, SDLScancode.SDL_SCANCODE_KP_DIVIDE, InputConstants.KEY_MULTIPLY, SDLScancode.SDL_SCANCODE_KP_MINUS,
        InputConstants.KEY_ADD,
         
        InputConstants.KEY_F4, InputConstants.KEY_F6, InputConstants.KEY_F7, InputConstants.KEY_F8, InputConstants.KEY_F9,
        InputConstants.KEY_F10, InputConstants.KEY_F12,
    };

    private static final List<InputConstants.Key> KEYS;

    static {
        List<InputConstants.Key> keys = new ArrayList<>(CODES.length);
        for (int code : CODES) {
            keys.add(InputConstants.Type.KEYBOARD.getOrCreate(code));
        }
        KEYS = List.copyOf(keys);
    }

    private SafeKeyPool() {
    }

     
    public static List<InputConstants.Key> keys() {
        return KEYS;
    }

     
    public static Optional<InputConstants.Key> firstFree(Collection<InputConstants.Key> used) {
        for (InputConstants.Key key : KEYS) {
            if (!used.contains(key)) {
                return Optional.of(key);
            }
        }
        return Optional.empty();
    }
}
