package it.axonos.keybinds.fabric.compat;

import com.mojang.blaze3d.platform.InputConstants;
import fi.dy.masa.malilib.config.ConfigManager;
import fi.dy.masa.malilib.event.InputEventHandler;
import fi.dy.masa.malilib.hotkeys.IHotkey;
import fi.dy.masa.malilib.hotkeys.IKeybind;
import fi.dy.masa.malilib.hotkeys.KeybindCategory;
import fi.dy.masa.malilib.hotkeys.KeybindMulti;
import fi.dy.masa.malilib.hotkeys.KeybindSettings;
import it.axonos.keybinds.external.ExternalKeybind;
import it.axonos.keybinds.external.ExternalKeybindSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class MaLiLibKeybindSource implements ExternalKeybindSource {

    public static final String MOD_ID = "malilib";
    private static final int MOUSE_OFFSET = 100;

    private final String modName;

    public MaLiLibKeybindSource(String modName) {
        this.modName = modName;
    }

    @Override
    public String modName() {
        return modName;
    }

    @Override
    public List<ExternalKeybind> keybinds() {
        List<ExternalKeybind> out = new ArrayList<>();
        for (KeybindCategory category : InputEventHandler.getKeybindManager().getKeybindCategories()) {
            for (IHotkey hotkey : category.getHotkeys()) {
                out.add(new Hotkey(category.getModName(), hotkey));
            }
        }
        return out;
    }

    @Override
    public void save() {
        InputEventHandler.getKeybindManager().updateUsedKeys();
        if (ConfigManager.getInstance() instanceof ConfigManager manager) {
            manager.saveAllConfigs();
        }
    }

    static InputConstants.Key toKey(int code) {
        if (code < -MOUSE_OFFSET) {
            return InputConstants.UNKNOWN;
        }
        return code < 0
            ? InputConstants.Type.MOUSE.getOrCreate(code + MOUSE_OFFSET)
            : InputConstants.Type.KEYBOARD.getOrCreate(code);
    }

    static int toCode(InputConstants.Key key) {
        return key.getType() == InputConstants.Type.MOUSE ? key.getValue() - MOUSE_OFFSET : key.getValue();
    }

    private static InputConstants.Key last(List<Integer> codes) {
        return codes.isEmpty() ? InputConstants.UNKNOWN : toKey(codes.get(codes.size() - 1));
    }

    private record Hotkey(String owner, IHotkey hotkey) implements ExternalKeybind {

        private IKeybind keybind() {
            return hotkey.getKeybind();
        }

        @Override
        public String id() {
            return MOD_ID + ":" + owner.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "_") + "." + hotkey.getName();
        }

        @Override
        public String label() {
            String name = hotkey.getConfigGuiDisplayName();
            return name == null || name.isBlank() ? hotkey.getName() : name;
        }

        @Override
        public String modName() {
            return owner;
        }

        @Override
        public InputConstants.Key defaultKey() {
            KeybindSettings settings = keybind().getSettings();
            return last(KeybindMulti.fromStorageString(keybind().getDefaultStringValue(), settings).getKeys());
        }

        @Override
        public InputConstants.Key key() {
            return last(keybind().getKeys());
        }

        @Override
        public List<InputConstants.Key> modifierKeys() {
            List<Integer> codes = keybind().getKeys();
            List<InputConstants.Key> out = new ArrayList<>();
            for (int i = 0; i < codes.size() - 1; i++) {
                out.add(toKey(codes.get(i)));
            }
            return out;
        }

        @Override
        public String formattedKey() {
            List<Integer> codes = keybind().getKeys();
            if (codes.isEmpty()) {
                return InputConstants.UNKNOWN.getDisplayName().getString();
            }
            return codes.stream().map(code -> toKey(code).getDisplayName().getString())
                .collect(Collectors.joining(" + "));
        }

        @Override
        public void setKey(InputConstants.Key key) {
            List<Integer> modifiers = new ArrayList<>(keybind().getKeys());
            if (!modifiers.isEmpty()) {
                modifiers.remove(modifiers.size() - 1);
            }
            keybind().clearKeys();
            if (key.equals(InputConstants.UNKNOWN)) {
                hotkey.markDirty();
                return;
            }
            modifiers.forEach(keybind()::addKey);
            keybind().addKey(toCode(key));
            hotkey.markDirty();
        }

        @Override
        public void resetToDefault() {
            keybind().resetToDefault();
            hotkey.markDirty();
        }

        @Override
        public boolean blocksOtherActions() {
            return !(keybind() instanceof KeybindMulti multi) || multi.getCallback() != null;
        }

        @Override
        public boolean activeInGame() {
            return keybind().getSettings().getContext() != KeybindSettings.Context.GUI;
        }

        @Override
        public boolean activeInGui() {
            return keybind().getSettings().getContext() != KeybindSettings.Context.INGAME;
        }
    }
}
