package it.axonos.keybinds.fabric.compat;

import com.g4mesoft.core.client.GSClientController;
import com.g4mesoft.hotkey.GSKeyBinding;
import com.g4mesoft.hotkey.GSMultiKey;
import com.g4mesoft.hotkey.GSKeyManager;
import com.mojang.blaze3d.platform.InputConstants;
import it.axonos.keybinds.external.ExternalKeybind;
import it.axonos.keybinds.external.ExternalKeybindSource;
import net.minecraft.network.chat.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public final class G4mespeedKeybindSource implements ExternalKeybindSource {

    public static final String MOD_ID = "g4mespeed";

    private static final String HOTKEY_FILE = "hotkeys.cfg";

    private final String modName;

    public G4mespeedKeybindSource(String modName) {
        this.modName = modName;
    }

    @Override
    public String modName() {
        return modName;
    }

    @Override
    public List<ExternalKeybind> keybinds() {
        GSKeyManager manager = GSClientController.getInstance().getKeyManager();
        if (manager == null) {
            return List.of();
        }
        List<ExternalKeybind> out = new ArrayList<>();
        for (GSKeyBinding binding : manager.getKeyBindings()) {
            out.add(new Hotkey(binding));
        }
        return out;
    }

    @Override
    public void save() {
        GSClientController controller = GSClientController.getInstance();
        File cache = controller.getCacheFile();
        if (cache != null) {
            controller.getKeyManager().saveKeys(new File(cache, HOTKEY_FILE));
        }
    }

    private static InputConstants.Key mainKey(GSMultiKey code) {
        return code.getKeyCount() == 0 ? InputConstants.UNKNOWN : code.get(code.getKeyCount() - 1);
    }

    private record Hotkey(GSKeyBinding binding) implements ExternalKeybind {

        @Override
        public String id() {
            return MOD_ID + ":" + binding.getCategory() + "." + binding.getName();
        }

        @Override
        public String label() {
            String key = "hotkey." + binding.getCategory() + "." + binding.getName();
            String label = Component.translatable(key).getString();
            return label.equals(key) ? binding.getName() : label;
        }

        @Override
        public InputConstants.Key defaultKey() {
            return mainKey(binding.getDefaultKey());
        }

        @Override
        public InputConstants.Key key() {
            return mainKey(binding.getKey());
        }

        @Override
        public List<InputConstants.Key> modifierKeys() {
            GSMultiKey code = binding.getKey();
            List<InputConstants.Key> out = new ArrayList<>();
            for (int i = 0; i < code.getKeyCount() - 1; i++) {
                out.add(code.get(i));
            }
            return out;
        }

        @Override
        public String formattedKey() {
            return binding.getLocalizedName().getString();
        }

        @Override
        public void setKey(InputConstants.Key key) {
            binding.setKey(key.equals(InputConstants.UNKNOWN) ? GSMultiKey.UNKNOWN_KEY : GSMultiKey.fromKey(key));
        }

        @Override
        public void resetToDefault() {
            binding.setKey(binding.getDefaultKey());
        }
    }
}
