package it.axonos.keybinds.platform;

import com.mojang.blaze3d.platform.InputConstants;

import java.util.Optional;

 
public final class KeyNames {

     
    public static final String UNBOUND = "key.keyboard.unknown";

    private KeyNames() {
    }

     
    public static String name(InputConstants.Key key) {
        return key.getName();
    }

     
    public static Optional<InputConstants.Key> tryParse(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(InputConstants.getKey(name.trim()));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

     
    public static InputConstants.Key parse(String name) {
        return tryParse(name).orElse(InputConstants.UNKNOWN);
    }

     
    public static boolean isUnbound(InputConstants.Key key) {
        return key == null || key.equals(InputConstants.UNKNOWN);
    }
}
