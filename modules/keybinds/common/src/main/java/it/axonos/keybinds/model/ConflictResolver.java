package it.axonos.keybinds.model;

import com.mojang.blaze3d.platform.InputConstants;
import it.axonos.keybinds.platform.KeybindCategories;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


public final class ConflictResolver {

    private ConflictResolver() {
    }


    public static final Comparator<KeybindEntry> PRIORITY = Comparator
        .comparingInt((KeybindEntry e) -> KeybindConflictIndex.isProtected(e) ? 0
            : KeybindCategories.isVanilla(e.category()) ? 1 : 2)
        .thenComparingInt(KeybindEntry::order);


    public static List<KeyChange> resolve(List<KeybindEntry> entries, ConflictRule rule) {
        List<KeybindEntry> ordered = new ArrayList<>(entries);
        ordered.sort(PRIORITY);

        Set<InputConstants.Key> used = usedKeys(entries);
        Map<InputConstants.Key, List<KeybindEntry>> keptByKey = new HashMap<>();
        Map<InputConstants.Key, List<KeybindEntry>> keptByModifier = new HashMap<>();
        List<KeyChange> changes = new ArrayList<>();

        for (KeybindEntry entry : ordered) {
            if (entry.isUnbound()) {
                continue;
            }
            if (!KeybindConflictIndex.isProtected(entry) && conflictsWithKept(entry, rule, keptByKey, keptByModifier)) {
                InputConstants.Key from = entry.stagedKey();
                InputConstants.Key to = SafeKeyPool.firstFree(used).orElse(InputConstants.UNKNOWN);
                entry.stage(to);
                changes.add(new KeyChange(entry, from, to));
                if (entry.isUnbound()) {
                    continue;
                }
                if (!entry.modifierKeys().isEmpty() && conflictsWithKept(entry, rule, keptByKey, keptByModifier)) {
                    entry.stageWithoutModifiers(to);
                }
                used.add(to);
            }
            keep(entry, keptByKey, keptByModifier);
        }
        return changes;
    }


    static Set<InputConstants.Key> usedKeys(List<KeybindEntry> entries) {
        Set<InputConstants.Key> used = new HashSet<>();
        for (KeybindEntry entry : entries) {
            if (!entry.isUnbound()) {
                used.add(entry.stagedKey());
            }
            used.addAll(entry.modifierKeys());
        }
        return used;
    }

    private static boolean conflictsWithKept(KeybindEntry entry, ConflictRule rule,
                                             Map<InputConstants.Key, List<KeybindEntry>> keptByKey,
                                             Map<InputConstants.Key, List<KeybindEntry>> keptByModifier) {
        if (ReservedKeys.isReserved(entry.stagedKey())) {
            return true;
        }
        Set<KeybindEntry> candidates = new LinkedHashSet<>(keptByKey.getOrDefault(entry.stagedKey(), List.of()));
        for (InputConstants.Key modifierKey : entry.modifierKeys()) {
            candidates.addAll(keptByKey.getOrDefault(modifierKey, List.of()));
        }
        candidates.addAll(keptByModifier.getOrDefault(entry.stagedKey(), List.of()));
        for (KeybindEntry kept : candidates) {
            if (rule.conflicts(entry, kept) || rule.conflicts(kept, entry)) {
                return true;
            }
        }
        return false;
    }

    private static void keep(KeybindEntry entry, Map<InputConstants.Key, List<KeybindEntry>> keptByKey,
                             Map<InputConstants.Key, List<KeybindEntry>> keptByModifier) {
        keptByKey.computeIfAbsent(entry.stagedKey(), k -> new ArrayList<>()).add(entry);
        for (InputConstants.Key modifierKey : entry.modifierKeys()) {
            keptByModifier.computeIfAbsent(modifierKey, k -> new ArrayList<>()).add(entry);
        }
    }
}
