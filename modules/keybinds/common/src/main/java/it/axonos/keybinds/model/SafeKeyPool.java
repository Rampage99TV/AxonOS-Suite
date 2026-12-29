package it.axonos.keybinds.model;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

 
public final class SafeKeyPool {

    private static final int[] CODES = {
         
        GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_F, GLFW.GLFW_KEY_G, GLFW.GLFW_KEY_H, GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X,
        GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V, GLFW.GLFW_KEY_B, GLFW.GLFW_KEY_N, GLFW.GLFW_KEY_M, GLFW.GLFW_KEY_J,
        GLFW.GLFW_KEY_K, GLFW.GLFW_KEY_U, GLFW.GLFW_KEY_I, GLFW.GLFW_KEY_O, GLFW.GLFW_KEY_P, GLFW.GLFW_KEY_Y,
        GLFW.GLFW_KEY_L, GLFW.GLFW_KEY_T,
         
        GLFW.GLFW_KEY_APOSTROPHE, GLFW.GLFW_KEY_SEMICOLON, GLFW.GLFW_KEY_COMMA, GLFW.GLFW_KEY_PERIOD,
        GLFW.GLFW_KEY_SLASH, GLFW.GLFW_KEY_LEFT_BRACKET, GLFW.GLFW_KEY_RIGHT_BRACKET, GLFW.GLFW_KEY_BACKSLASH,
        GLFW.GLFW_KEY_MINUS, GLFW.GLFW_KEY_EQUAL, GLFW.GLFW_KEY_GRAVE_ACCENT,
         
        GLFW.GLFW_KEY_KP_0, GLFW.GLFW_KEY_KP_1, GLFW.GLFW_KEY_KP_2, GLFW.GLFW_KEY_KP_3, GLFW.GLFW_KEY_KP_4,
        GLFW.GLFW_KEY_KP_5, GLFW.GLFW_KEY_KP_6, GLFW.GLFW_KEY_KP_7, GLFW.GLFW_KEY_KP_8, GLFW.GLFW_KEY_KP_9,
        GLFW.GLFW_KEY_KP_DECIMAL, GLFW.GLFW_KEY_KP_DIVIDE, GLFW.GLFW_KEY_KP_MULTIPLY, GLFW.GLFW_KEY_KP_SUBTRACT,
        GLFW.GLFW_KEY_KP_ADD,
         
        GLFW.GLFW_KEY_F4, GLFW.GLFW_KEY_F6, GLFW.GLFW_KEY_F7, GLFW.GLFW_KEY_F8, GLFW.GLFW_KEY_F9,
        GLFW.GLFW_KEY_F10, GLFW.GLFW_KEY_F12,
    };

    private static final List<InputConstants.Key> KEYS;

    static {
        List<InputConstants.Key> keys = new ArrayList<>(CODES.length);
        for (int code : CODES) {
            keys.add(InputConstants.Type.KEYSYM.getOrCreate(code));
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
