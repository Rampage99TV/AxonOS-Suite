package it.axonos.keybinds.model;

import it.axonos.keybinds.external.ExternalKeybind;
import it.axonos.keybinds.external.ExternalKeybindSource;
import it.axonos.keybinds.external.ExternalKeybinds;
import it.axonos.keybinds.platform.IKeybindPlatformHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.resources.language.I18n;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class KeybindScanner {

    private KeybindScanner() {
    }

    public static List<KeybindEntry> scan(Options options, IKeybindPlatformHelper platform) {
        KeyMapping[] mappings = options.keyMappings;
        List<KeybindEntry> entries = new ArrayList<>(mappings.length);
        for (int i = 0; i < mappings.length; i++) {
            KeyMapping mapping = mappings[i];
            String category = mapping.getCategory();
            entries.add(new KeybindEntry(
                mapping,
                mapping.getName(),
                I18n.get(mapping.getName()),
                category,
                platform.getModDisplayNameForCategory(category),
                mapping.getDefaultKey(),
                platform.getBoundKey(mapping),
                i,
                platform.getModifierKeys(mapping),
                platform.getFormattedKeyName(mapping))
                .withDefaultModifiers(platform.getDefaultModifierKeys(mapping)));
        }
        int order = mappings.length;
        for (Map.Entry<ExternalKeybindSource, List<ExternalKeybind>> source : ExternalKeybinds.snapshot().entrySet()) {
            for (ExternalKeybind bind : source.getValue()) {
                entries.add(KeybindEntry.external(source.getKey(), bind, order++));
            }
        }
        return entries;
    }
}
