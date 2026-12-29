package it.axonos.keybinds.external;

import com.mojang.blaze3d.platform.InputConstants;

import java.util.List;

public interface ExternalKeybind {

    String id();

    String label();

    InputConstants.Key defaultKey();

    InputConstants.Key key();

    List<InputConstants.Key> modifierKeys();

    String formattedKey();

    void setKey(InputConstants.Key key);

    void resetToDefault();

    default String modName() {
        return null;
    }

    default boolean blocksOtherActions() {
        return true;
    }

    default boolean activeInGame() {
        return true;
    }

    default boolean activeInGui() {
        return false;
    }
}
