package it.axonos.keybinds.model;

import it.axonos.keybinds.platform.KeyNames;
import org.jetbrains.annotations.Nullable;

 
public final class DebugCombos {

    public static final String CATEGORY = "key.category.minecraft.debug";
    public static final String OVERLAY = "key.debug.overlay";
    public static final String MODIFIER = "key.debug.modifier";

    private DebugCombos() {
    }

     
    public static boolean isDebug(KeybindEntry entry) {
        return CATEGORY.equals(entry.category());
    }

     
    public static boolean isCombo(KeybindEntry entry) {
        return isCombo(entry.id(), entry.category());
    }

     
    public static boolean isCombo(String id, String category) {
        return CATEGORY.equals(category) && !OVERLAY.equals(id) && !MODIFIER.equals(id);
    }

     
    public static @Nullable Boolean conflicts(KeybindEntry a, KeybindEntry b) {
        boolean comboA = isCombo(a);
        boolean comboB = isCombo(b);
        if (comboA && comboB) {
            return a != b && !KeyNames.isUnbound(a.stagedKey()) && a.stagedKey().equals(b.stagedKey());
        }
        if (comboA || comboB) {
            return false;
        }
        if (isDebug(a) && isDebug(b)) {
            return false;
        }
        return null;
    }
}
