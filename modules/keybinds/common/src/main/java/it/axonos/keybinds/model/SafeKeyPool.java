package it.axonos.keybinds.model;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.sdl.SDLScancode;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

 
public final class SafeKeyPool {

    private static final int[] CODES = {
         
        SDLScancode.SDL_SCANCODE_R, SDLScancode.SDL_SCANCODE_F, SDLScancode.SDL_SCANCODE_G, SDLScancode.SDL_SCANCODE_H, SDLScancode.SDL_SCANCODE_Z, SDLScancode.SDL_SCANCODE_X,
        SDLScancode.SDL_SCANCODE_C, SDLScancode.SDL_SCANCODE_V, SDLScancode.SDL_SCANCODE_B, SDLScancode.SDL_SCANCODE_N, SDLScancode.SDL_SCANCODE_M, SDLScancode.SDL_SCANCODE_J,
        SDLScancode.SDL_SCANCODE_K, SDLScancode.SDL_SCANCODE_U, SDLScancode.SDL_SCANCODE_I, SDLScancode.SDL_SCANCODE_O, SDLScancode.SDL_SCANCODE_P, SDLScancode.SDL_SCANCODE_Y,
        SDLScancode.SDL_SCANCODE_L, SDLScancode.SDL_SCANCODE_T,
         
        SDLScancode.SDL_SCANCODE_APOSTROPHE, SDLScancode.SDL_SCANCODE_SEMICOLON, SDLScancode.SDL_SCANCODE_COMMA, SDLScancode.SDL_SCANCODE_PERIOD,
        SDLScancode.SDL_SCANCODE_SLASH, SDLScancode.SDL_SCANCODE_LEFTBRACKET, SDLScancode.SDL_SCANCODE_RIGHTBRACKET, SDLScancode.SDL_SCANCODE_BACKSLASH,
        SDLScancode.SDL_SCANCODE_MINUS, SDLScancode.SDL_SCANCODE_EQUALS, SDLScancode.SDL_SCANCODE_GRAVE,
         
        SDLScancode.SDL_SCANCODE_KP_0, SDLScancode.SDL_SCANCODE_KP_1, SDLScancode.SDL_SCANCODE_KP_2, SDLScancode.SDL_SCANCODE_KP_3, SDLScancode.SDL_SCANCODE_KP_4,
        SDLScancode.SDL_SCANCODE_KP_5, SDLScancode.SDL_SCANCODE_KP_6, SDLScancode.SDL_SCANCODE_KP_7, SDLScancode.SDL_SCANCODE_KP_8, SDLScancode.SDL_SCANCODE_KP_9,
        SDLScancode.SDL_SCANCODE_KP_PERIOD, SDLScancode.SDL_SCANCODE_KP_DIVIDE, SDLScancode.SDL_SCANCODE_KP_MULTIPLY, SDLScancode.SDL_SCANCODE_KP_MINUS,
        SDLScancode.SDL_SCANCODE_KP_PLUS,
         
        SDLScancode.SDL_SCANCODE_F4, SDLScancode.SDL_SCANCODE_F6, SDLScancode.SDL_SCANCODE_F7, SDLScancode.SDL_SCANCODE_F8, SDLScancode.SDL_SCANCODE_F9,
        SDLScancode.SDL_SCANCODE_F10, SDLScancode.SDL_SCANCODE_F12,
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
