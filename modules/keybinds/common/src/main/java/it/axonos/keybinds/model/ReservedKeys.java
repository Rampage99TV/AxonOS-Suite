package it.axonos.keybinds.model;

import com.mojang.blaze3d.platform.InputConstants;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.Map;


public final class ReservedKeys {

    private static final Map<InputConstants.Key, String> RESERVED = Map.of(
        InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_F1), "Hide HUD",
        InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_F3), "Debug screen (F3 + key combos)");

    private ReservedKeys() {
    }

    public static boolean isReserved(InputConstants.Key key) {
        return RESERVED.containsKey(key);
    }


    public static @Nullable String describe(InputConstants.Key key) {
        return RESERVED.get(key);
    }
}
