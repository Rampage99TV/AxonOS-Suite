package it.axonos.keybinds.model;

import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;


public final class AutoBindService {

    private AutoBindService() {
    }


    public static List<KeyChange> autoBind(List<KeybindEntry> entries) {
        return autoBind(entries, entry -> true);
    }


    public static List<KeyChange> autoBind(List<KeybindEntry> entries, Predicate<KeybindEntry> filter) {
        Set<InputConstants.Key> used = ConflictResolver.usedKeys(entries);
        List<KeyChange> changes = new ArrayList<>();
        List<KeybindEntry> ordered = new ArrayList<>(entries);
        ordered.sort((a, b) -> Integer.compare(a.order(), b.order()));
        for (KeybindEntry entry : ordered) {
            if (!entry.isUnbound() || entry.external() != null || !filter.test(entry)) {
                continue;
            }
            Optional<InputConstants.Key> free = SafeKeyPool.firstFree(used);
            if (free.isEmpty()) {
                break;
            }
            InputConstants.Key from = entry.stagedKey();
            entry.stage(free.get());
            used.add(free.get());
            changes.add(new KeyChange(entry, from, free.get()));
        }
        return changes;
    }
}
