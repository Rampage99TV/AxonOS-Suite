package it.axonos.keybinds.external;

import java.util.List;

public interface ExternalKeybindSource {

    String modName();

    List<ExternalKeybind> keybinds();

    void save();
}
