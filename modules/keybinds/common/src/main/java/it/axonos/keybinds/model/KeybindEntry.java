package it.axonos.keybinds.model;

import com.mojang.blaze3d.platform.InputConstants;
import it.axonos.keybinds.external.ExternalKeybind;
import it.axonos.keybinds.external.ExternalKeybindSource;
import it.axonos.keybinds.platform.KeyNames;
import net.minecraft.client.KeyMapping;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

 
public final class KeybindEntry {

    private final @Nullable KeyMapping mapping;
    private @Nullable ExternalKeybind external;
    private @Nullable ExternalKeybindSource externalSource;
    private final String id;
    private final String label;
    private final String category;
    private final String modName;
    private final InputConstants.Key defaultKey;
    private final int order;
    private List<InputConstants.Key> savedModifiers;
    private List<InputConstants.Key> stagedModifiers;
    private List<InputConstants.Key> defaultModifiers;
    private final Function<InputConstants.Key, String> keyFormatter;

    private InputConstants.Key savedKey;
    private InputConstants.Key stagedKey;
    private int conflictPartners;

     
    public KeybindEntry(@Nullable KeyMapping mapping, String id, String label, String category, String modName,
                        InputConstants.Key defaultKey, InputConstants.Key savedKey, int order,
                        List<InputConstants.Key> modifierKeys, Function<InputConstants.Key, String> keyFormatter) {
        this.mapping = mapping;
        this.id = Objects.requireNonNull(id);
        this.label = label;
        this.category = category;
        this.modName = modName;
        this.defaultKey = defaultKey;
        this.savedKey = savedKey;
        this.stagedKey = savedKey;
        this.order = order;
        this.savedModifiers = List.copyOf(modifierKeys);
        this.stagedModifiers = this.savedModifiers;
        this.defaultModifiers = this.savedModifiers;
        this.keyFormatter = Objects.requireNonNull(keyFormatter);
    }

    public static KeybindEntry external(ExternalKeybindSource source, ExternalKeybind bind, int order) {
        String modName = bind.modName() != null ? bind.modName() : source.modName();
        List<InputConstants.Key> modifiers = bind.modifierKeys();
        Function<InputConstants.Key, String> formatter = key -> Stream.concat(modifiers.stream(), Stream.of(key))
            .map(k -> k.getDisplayName().getString())
            .collect(Collectors.joining(" + "));
        KeybindEntry entry = new KeybindEntry(null, bind.id(), bind.label(), EXTERNAL_CATEGORY_PREFIX + modName,
            modName, bind.defaultKey(), bind.key(), order, modifiers, formatter);
        entry.external = bind;
        entry.externalSource = source;
        return entry;
    }

    public static final String EXTERNAL_CATEGORY_PREFIX = "axonos_keybinds.external.";

    public @Nullable KeyMapping mapping() {
        return mapping;
    }

    public @Nullable ExternalKeybind external() {
        return external;
    }

    public @Nullable ExternalKeybindSource externalSource() {
        return externalSource;
    }

    public String id() {
        return id;
    }

    public String label() {
        return label;
    }

    public String category() {
        return category;
    }

    public String modName() {
        return modName;
    }

    public InputConstants.Key defaultKey() {
        return defaultKey;
    }

    public InputConstants.Key savedKey() {
        return savedKey;
    }

    public InputConstants.Key stagedKey() {
        return stagedKey;
    }

    public int order() {
        return order;
    }

    public List<InputConstants.Key> modifierKeys() {
        return stagedModifiers;
    }

    KeybindEntry withDefaultModifiers(List<InputConstants.Key> modifiers) {
        this.defaultModifiers = List.copyOf(modifiers);
        return this;
    }

    boolean dropsModifiers() {
        return stagedModifiers.isEmpty() && !savedModifiers.isEmpty();
    }

    boolean isStagedAtDefault() {
        return stagedKey.equals(defaultKey) && stagedModifiers.equals(defaultModifiers);
    }

     
    public String displayKeyName() {
        return dropsModifiers() ? stagedKey.getDisplayName().getString() : keyFormatter.apply(stagedKey);
    }

     
    public void stage(InputConstants.Key key) {
        this.stagedKey = key == null ? InputConstants.UNKNOWN : key;
        this.stagedModifiers = !stagedKey.equals(savedKey) && stagedKey.equals(defaultKey) ? defaultModifiers : savedModifiers;
    }

    void stageWithoutModifiers(InputConstants.Key key) {
        stage(key);
        this.stagedModifiers = List.of();
    }

     
    public void discard() {
        this.stagedKey = savedKey;
        this.stagedModifiers = savedModifiers;
    }

     
    void markSaved() {
        this.savedKey = stagedKey;
        this.savedModifiers = stagedModifiers;
    }

    public boolean isUnbound() {
        return KeyNames.isUnbound(stagedKey);
    }

    public boolean isDirty() {
        return !stagedKey.equals(savedKey);
    }

    public boolean isModified() {
        return !stagedKey.equals(defaultKey);
    }

     
    public int conflictPartners() {
        return conflictPartners;
    }

     
    public int conflictGroupSize() {
        return conflictPartners == 0 ? 0 : conflictPartners + 1;
    }

    public boolean hasConflict() {
        return conflictPartners > 0;
    }

    void setConflictPartners(int conflictPartners) {
        this.conflictPartners = conflictPartners;
    }

    @Override
    public String toString() {
        return id + "=" + stagedKey.getName();
    }
}
