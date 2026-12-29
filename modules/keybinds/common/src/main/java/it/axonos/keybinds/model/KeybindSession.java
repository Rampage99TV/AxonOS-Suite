package it.axonos.keybinds.model;

import com.mojang.blaze3d.platform.InputConstants;
import it.axonos.keybinds.AxonKeybindsCommon;
import it.axonos.keybinds.external.ExternalKeybind;
import it.axonos.keybinds.external.ExternalKeybindSource;
import it.axonos.keybinds.external.ExternalKeybinds;
import it.axonos.keybinds.platform.IKeybindPlatformHelper;
import it.axonos.keybinds.platform.KeyNames;
import it.axonos.keybinds.platform.KeybindServices;
import it.axonos.keybinds.profile.KeybindProfile;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class KeybindSession {

    private final List<KeybindEntry> entries;
    private final Map<String, KeybindEntry> byId;
    private final ConflictRule rule;
    private final IKeybindPlatformHelper platform;
    private KeybindConflictIndex index;

    public KeybindSession(List<KeybindEntry> entries, ConflictRule rule, IKeybindPlatformHelper platform) {
        this.entries = List.copyOf(entries);
        this.byId = this.entries.stream()
            .collect(Collectors.toMap(KeybindEntry::id, Function.identity(), (a, b) -> a, LinkedHashMap::new));
        this.rule = rule;
        this.platform = platform;
        refresh();
    }

    public static KeybindSession capture() {
        IKeybindPlatformHelper platform = KeybindServices.PLATFORM;
        return new KeybindSession(KeybindScanner.scan(Minecraft.getInstance().options, platform),
            ConflictRule.of(platform), platform);
    }

    public KeybindConflictIndex refresh() {
        index = KeybindConflictIndex.build(entries, rule);
        return index;
    }

    public List<KeybindEntry> entries() {
        return entries;
    }

    public Optional<KeybindEntry> entry(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    public KeybindConflictIndex index() {
        return index;
    }

    public KeybindStats stats() {
        return index.stats();
    }

    public void stage(KeybindEntry entry, InputConstants.Key key) {
        entry.stage(key);
        refresh();
    }

    public void resetToDefault(KeybindEntry entry) {
        entry.stage(entry.defaultKey());
        refresh();
    }

    public void resetAllToDefault() {
        entries.forEach(entry -> entry.stage(entry.defaultKey()));
        refresh();
    }

    public void discardAll() {
        entries.forEach(KeybindEntry::discard);
        refresh();
    }

    public List<KeyChange> resolveConflicts() {
        List<KeyChange> changes = ConflictResolver.resolve(entries, rule);
        refresh();
        return changes;
    }

    public List<KeyChange> autoBindUnassigned(Predicate<KeybindEntry> filter) {
        List<KeyChange> changes = AutoBindService.autoBind(entries, filter);
        refresh();
        return changes;
    }

    public int stageProfile(KeybindProfile profile) {
        int staged = 0;
        for (Map.Entry<String, String> binding : profile.bindings().entrySet()) {
            KeybindEntry entry = byId.get(binding.getKey());
            Optional<InputConstants.Key> key = KeyNames.tryParse(binding.getValue());
            if (entry != null && key.isPresent()) {
                entry.stage(key.get());
                staged++;
            }
        }
        refresh();
        return staged;
    }

    public Map<String, String> stagedBindings(boolean onlyModified) {
        Map<String, String> out = new LinkedHashMap<>();
        for (KeybindEntry entry : entries) {
            if (!onlyModified || entry.isModified()) {
                out.put(entry.id(), KeyNames.name(entry.stagedKey()));
            }
        }
        return out;
    }

    public boolean isDirty() {
        return index.stats().dirty() > 0;
    }

    public int commit() {
        List<KeybindEntry> dirty = entries.stream().filter(KeybindEntry::isDirty).toList();
        Map<String, String> before = new LinkedHashMap<>();
        dirty.forEach(entry -> before.put(entry.id(), KeyNames.name(entry.savedKey())));
        int saved = apply();
        Map<String, String> after = new LinkedHashMap<>();
        String label = "";
        for (KeybindEntry entry : dirty) {
            if (entry.isDirty()) {
                before.remove(entry.id());
            } else {
                after.put(entry.id(), KeyNames.name(entry.savedKey()));
                label = entry.label();
            }
        }
        KeybindHistory.record(before, after, label);
        return saved;
    }

    int apply() {
        int saved = 0;
        boolean vanillaSaved = false;
        Set<ExternalKeybindSource> externalSaved = new LinkedHashSet<>();
        for (KeybindEntry entry : entries) {
            if (!entry.isDirty()) {
                continue;
            }
            ExternalKeybind external = entry.external();
            if (external != null && entry.externalSource() != null) {
                if (applyExternal(entry, external)) {
                    externalSaved.add(entry.externalSource());
                    saved++;
                }
                continue;
            }
            KeyMapping mapping = entry.mapping();
            if (mapping == null) {
                continue;
            }
            vanillaSaved = true;
            if (entry.isStagedAtDefault()) {
                platform.resetToDefault(mapping);
            } else if (entry.dropsModifiers()) {
                platform.applyKeyWithoutModifiers(mapping, entry.stagedKey());
            } else {
                platform.applyKey(mapping, entry.stagedKey());
            }
            entry.markSaved(platform.getFormattedKeyName(mapping));
            saved++;
        }
        if (vanillaSaved) {
            KeyMapping.resetMapping();
            Minecraft.getInstance().options.save();
        }
        externalSaved.forEach(ExternalKeybinds::save);
        refresh();
        return saved;
    }

    private static boolean applyExternal(KeybindEntry entry, ExternalKeybind external) {
        try {
            if (entry.stagedKey().equals(entry.defaultKey())) {
                external.resetToDefault();
            } else {
                external.setKey(entry.stagedKey());
            }
        } catch (RuntimeException | LinkageError e) {
            AxonKeybindsCommon.LOGGER.warn("Could not rebind {} of {}", entry.id(), entry.modName(), e);
            return false;
        }
        entry.markSaved(external.formattedKey());
        return true;
    }
}
