package it.axonos.keybinds.platform;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

import java.util.List;

 
public interface IKeybindPlatformHelper {

     
    default boolean isConflicting(KeyMapping a, KeyMapping b) {
        return isConflicting(a, getBoundKey(a), getModifierKeys(a), b, getBoundKey(b), getModifierKeys(b));
    }

     
    boolean isConflicting(KeyMapping a, InputConstants.Key keyA, List<InputConstants.Key> modifiersA,
                          KeyMapping b, InputConstants.Key keyB, List<InputConstants.Key> modifiersB);

     
    default InputConstants.Key getBoundKey(KeyMapping mapping) {
        return KeyNames.parse(mapping.saveString());
    }

     
    default List<InputConstants.Key> getModifierKeys(KeyMapping mapping) {
        return List.of();
    }


    default List<InputConstants.Key> getDefaultModifierKeys(KeyMapping mapping) {
        return List.of();
    }

     
    String getFormattedKeyName(KeyMapping mapping);

     
    default String formatKey(KeyMapping mapping, InputConstants.Key key) {
        return key.getDisplayName().getString();
    }

     
    default void applyKey(KeyMapping mapping, InputConstants.Key key) {
        mapping.setKey(key);
    }


    default void applyKeyWithoutModifiers(KeyMapping mapping, InputConstants.Key key) {
        applyKey(mapping, key);
    }

     
    default void resetToDefault(KeyMapping mapping) {
        mapping.setKey(mapping.getDefaultKey());
    }

     
    default String getModDisplayNameForCategory(String category) {
        return KeybindCategories.modDisplayName(category);
    }

     
    default String getCategoryDisplayName(String category) {
        return KeybindCategories.displayName(category);
    }
}
