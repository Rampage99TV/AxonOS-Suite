package it.axonos.keybinds.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import it.axonos.keybinds.platform.IKeybindPlatformHelper;
import it.axonos.keybinds.platform.KeyNames;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;

import java.util.List;

 
public final class FabricKeybindPlatformHelper implements IKeybindPlatformHelper {

    @Override
    public boolean isConflicting(KeyMapping a, InputConstants.Key keyA, List<InputConstants.Key> modifiersA,
                                 KeyMapping b, InputConstants.Key keyB, List<InputConstants.Key> modifiersB) {
        return a != b && !KeyNames.isUnbound(keyA) && keyA.equals(keyB);
    }

    @Override
    public InputConstants.Key getBoundKey(KeyMapping mapping) {
        return KeyMappingHelper.getBoundKeyOf(mapping);
    }

    @Override
    public String getFormattedKeyName(KeyMapping mapping) {
        return mapping.getTranslatedKeyMessage().getString();
    }
}
