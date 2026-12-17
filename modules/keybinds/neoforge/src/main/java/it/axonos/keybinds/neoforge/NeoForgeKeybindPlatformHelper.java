package it.axonos.keybinds.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import it.axonos.keybinds.platform.IKeybindPlatformHelper;
import it.axonos.keybinds.platform.KeyNames;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;

import java.util.List;

 
public final class NeoForgeKeybindPlatformHelper implements IKeybindPlatformHelper {

    @Override
    public boolean isConflicting(KeyMapping a, InputConstants.Key keyA, KeyMapping b, InputConstants.Key keyB) {
        if (a == b || KeyNames.isUnbound(keyA) || KeyNames.isUnbound(keyB)) {
            return false;
        }
        IKeyConflictContext contextA = a.getKeyConflictContext();
        IKeyConflictContext contextB = b.getKeyConflictContext();
        if (!contextA.conflicts(contextB) && !contextB.conflicts(contextA)) {
            return false;
        }
        KeyModifier modifierA = a.getKeyModifier();
        KeyModifier modifierB = b.getKeyModifier();
         
        if (modifierA.matches(keyB) || modifierB.matches(keyA)) {
            return true;
        }
        if (!keyA.equals(keyB)) {
            return false;
        }
         
        return modifierA == modifierB
            || (contextA.conflicts(KeyConflictContext.IN_GAME)
                && (modifierA == KeyModifier.NONE || modifierB == KeyModifier.NONE));
    }

    @Override
    public InputConstants.Key getBoundKey(KeyMapping mapping) {
        return mapping.getKey();
    }

    @Override
    public List<InputConstants.Key> getModifierKeys(KeyMapping mapping) {
        return List.of(mapping.getKeyModifier().codes());
    }

    @Override
    public String getFormattedKeyName(KeyMapping mapping) {
         
        return mapping.getTranslatedKeyMessage().getString();
    }

    @Override
    public String formatKey(KeyMapping mapping, InputConstants.Key key) {
        return mapping.getKeyModifier().getCombinedName(key, key::getDisplayName).getString();
    }

    @Override
    public void resetToDefault(KeyMapping mapping) {
        mapping.setToDefault();
    }
}
