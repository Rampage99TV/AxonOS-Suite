package it.axonos.keybinds.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import it.axonos.core.config.AxonConfigManager;
import it.axonos.keybinds.AxonKeybindsCommon;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

 
public final class KeybindSettings {

     
    public boolean replaceVanillaScreen = true;

    public String keyboardLayout;

    public String keyboardLanguage;

    private static KeybindSettings instance;

    public static KeybindSettings get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    public KeyboardLayout.Size keyboardSize() {
        return parse(KeyboardLayout.Size.class, keyboardLayout);
    }

    public KeyboardLayout.Language keyboardLanguage() {
        return parse(KeyboardLayout.Language.class, keyboardLanguage);
    }

    public void setKeyboardSize(KeyboardLayout.Size size) {
        keyboardLayout = size == null ? null : size.name().toLowerCase(Locale.ROOT);
        save();
    }

    public void setKeyboardLanguage(KeyboardLayout.Language language) {
        keyboardLanguage = language == null ? null : language.name().toLowerCase(Locale.ROOT);
        save();
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String value) {
        if (value == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public void save() {
        Path file = file();
        try {
            AxonConfigManager.writeJson(file, AxonConfigManager.GSON.toJsonTree(this));
        } catch (IOException e) {
            AxonKeybindsCommon.LOGGER.warn("Could not write {}", file, e);
        }
    }

    private static Path file() {
        return AxonConfigManager.moduleDir(AxonKeybindsCommon.MODULE_NAME).resolve("settings.json");
    }

    private static KeybindSettings load() {
        Path file = file();
        if (!Files.isRegularFile(file)) {
            KeybindSettings defaults = new KeybindSettings();
            try {
                AxonConfigManager.writeJson(file, AxonConfigManager.GSON.toJsonTree(defaults));
            } catch (IOException e) {
                AxonKeybindsCommon.LOGGER.warn("Could not write {}", file, e);
            }
            return defaults;
        }
        Optional<JsonElement> json = AxonConfigManager.readJson(file);
        try {
            KeybindSettings settings = json.map(j -> AxonConfigManager.GSON.fromJson(j, KeybindSettings.class)).orElse(null);
            return settings != null ? settings : new KeybindSettings();
        } catch (JsonParseException e) {
            AxonKeybindsCommon.LOGGER.warn("Ignoring malformed {}: {}", file, e.getMessage());
            return new KeybindSettings();
        }
    }
}
