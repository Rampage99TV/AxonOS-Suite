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
    public boolean isConflicting(KeyMapping a, InputConstants.Key keyA, List<InputConstants.Key> modifiersA,
                                 KeyMapping b, InputConstants.Key keyB, List<InputConstants.Key> modifiersB) {
        if (a == b || KeyNames.isUnbound(keyA) || KeyNames.isUnbound(keyB)) {
            return false;
        }
        IKeyConflictContext contextA = a.getKeyConflictContext();
        IKeyConflictContext contextB = b.getKeyConflictContext();
        if (!contextA.conflicts(contextB) && !contextB.conflicts(contextA)) {
            return false;
        }
         
        if (modifiersA.contains(keyB) || modifiersB.contains(keyA)) {
            return true;
        }
        if (!keyA.equals(keyB)) {
            return false;
        }
         
        return modifiersA.equals(modifiersB)
            || (contextA.conflicts(KeyConflictContext.IN_GAME)
                && (modifiersA.isEmpty() || modifiersB.isEmpty()));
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
    public List<InputConstants.Key> getDefaultModifierKeys(KeyMapping mapping) {
        return List.of(mapping.getDefaultKeyModifier().codes());
    }

    @Override
    public void applyKeyWithoutModifiers(KeyMapping mapping, InputConstants.Key key) {
        mapping.setKeyModifierAndCode(KeyModifier.NONE, key);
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
