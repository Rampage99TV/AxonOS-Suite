package it.axonos.keybinds.model;

import com.mojang.blaze3d.platform.InputConstants;
import it.axonos.keybinds.platform.KeyNames;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


public final class KeybindConflictIndex {


    public static final Set<String> PROTECTED_IDS = Set.of(
        "key.forward", "key.back", "key.left", "key.right", "key.jump", "key.sneak", "key.sprint",
        "key.attack", "key.use", "key.inventory", "key.drop");

    private final List<KeybindEntry> entries;
    private final Map<InputConstants.Key, List<KeybindEntry>> byKey = new LinkedHashMap<>();

    private final Map<InputConstants.Key, List<KeybindEntry>> byModifierKey = new LinkedHashMap<>();
    private final Set<InputConstants.Key> conflictingKeys = new LinkedHashSet<>();
    private final ConflictRule rule;
    private final KeybindStats stats;

    private KeybindConflictIndex(List<KeybindEntry> entries, ConflictRule rule) {
        this.entries = List.copyOf(entries);
        this.rule = rule;
        for (KeybindEntry entry : this.entries) {
            if (!entry.isUnbound()) {
                byKey.computeIfAbsent(entry.stagedKey(), k -> new ArrayList<>()).add(entry);
                for (InputConstants.Key modifierKey : entry.modifierKeys()) {
                    byModifierKey.computeIfAbsent(modifierKey, k -> new ArrayList<>()).add(entry);
                }
            }
        }

        int conflictingBinds = 0;
        int unassigned = 0;
        int modified = 0;
        int dirty = 0;
        for (KeybindEntry entry : this.entries) {
            int partners = 0;
            if (!entry.isUnbound()) {
                for (KeybindEntry other : candidates(entry)) {
                    if (other != entry && (rule.conflicts(entry, other) || rule.conflicts(other, entry))) {
                        partners++;
                    }
                }

                if (ReservedKeys.isReserved(entry.stagedKey())) {
                    partners++;
                }
            }
            entry.setConflictPartners(partners);
            if (partners > 0) {
                conflictingBinds++;
                conflictingKeys.add(entry.stagedKey());
            }
            if (entry.isUnbound() && entry.external() == null) {
                unassigned++;
            }
            if (entry.isModified()) {
                modified++;
            }
            if (entry.isDirty()) {
                dirty++;
            }
        }
        this.stats = new KeybindStats(this.entries.size(), conflictingKeys.size(), conflictingBinds, unassigned,
            modified, dirty);
    }


    public static KeybindConflictIndex build(List<KeybindEntry> entries, ConflictRule rule) {
        return new KeybindConflictIndex(entries, rule);
    }


    private Set<KeybindEntry> candidates(KeybindEntry entry) {
        Set<KeybindEntry> out = new LinkedHashSet<>(byKey.getOrDefault(entry.stagedKey(), List.of()));
        for (InputConstants.Key modifierKey : entry.modifierKeys()) {
            out.addAll(byKey.getOrDefault(modifierKey, List.of()));
        }
        out.addAll(byModifierKey.getOrDefault(entry.stagedKey(), List.of()));
        return out;
    }

    public List<KeybindEntry> entries() {
        return entries;
    }


    public List<KeybindEntry> entriesOn(InputConstants.Key key) {
        return Collections.unmodifiableList(byKey.getOrDefault(key, List.of()));
    }


    public int countOn(InputConstants.Key key) {
        return byKey.getOrDefault(key, List.of()).size();
    }


    public boolean isFree(InputConstants.Key key) {
        return !KeyNames.isUnbound(key) && countOn(key) == 0 && !ReservedKeys.isReserved(key);
    }


    public boolean isConflicting(InputConstants.Key key) {
        return conflictingKeys.contains(key);
    }


    public Set<InputConstants.Key> conflictingKeys() {
        return Collections.unmodifiableSet(conflictingKeys);
    }


    public List<KeybindEntry> conflictsOf(KeybindEntry entry) {
        List<KeybindEntry> out = new ArrayList<>();
        if (entry.isUnbound()) {
            return out;
        }
        for (KeybindEntry other : candidates(entry)) {
            if (other != entry && (rule.conflicts(entry, other) || rule.conflicts(other, entry))) {
                out.add(other);
            }
        }
        return out;
    }

    public ConflictRule rule() {
        return rule;
    }

    public KeybindStats stats() {
        return stats;
    }


    public static boolean isProtected(KeybindEntry entry) {
        return PROTECTED_IDS.contains(entry.id());
    }
}
