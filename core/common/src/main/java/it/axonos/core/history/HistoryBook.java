package it.axonos.core.history;

import it.axonos.core.AxonCoreCommon;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;
import java.util.function.LongSupplier;


public final class HistoryBook<M extends HistoryModule> {

    @FunctionalInterface
    public interface Edit {
        void run() throws IOException;
    }

    public record Outcome<M extends HistoryModule>(@Nullable M changed, Component message) {

        public boolean success() {
            return changed != null;
        }
    }

    private final HistoryLog log;
    private final LongSupplier clock;
    private final Map<String, M> modules = new LinkedHashMap<>();

    public HistoryBook(HistoryLog log, LongSupplier clock) {
        this.log = log;
        this.clock = clock;
    }

    public synchronized void register(M module) {
        modules.put(module.id(), module);
    }

    public synchronized Collection<M> modules() {
        return List.copyOf(modules.values());
    }

    public List<HistoryEntry> entries() {
        return log.entries();
    }

    @Nullable
    private synchronized M module(String id) {
        return modules.get(id);
    }

    public void track(String moduleId, String author, HistoryNote note, Edit edit) throws IOException {
        M module = module(moduleId);
        Map<String, String> before = module == null ? null : tryRead(module);
        edit.run();
        Map<String, String> after = before == null ? null : tryRead(module);
        if (after != null) {
            record(moduleId, author, note, compare(before, after));
        }
    }

    public void record(String moduleId, String author, HistoryNote note, List<HistoryChange> changes) {
        if (!changes.isEmpty()) {
            log.add(clock.getAsLong(), moduleId, author, note, changes);
        }
    }

    @Nullable
    private static Map<String, String> tryRead(HistoryModule module) {
        try {
            return module.read();
        } catch (IOException e) {
            AxonCoreCommon.LOGGER.error("Cannot read the files of {}: this change is not in the history", module.id(), e);
            return null;
        }
    }

    private static List<HistoryChange> compare(Map<String, String> before, Map<String, String> after) {
        List<HistoryChange> changes = new ArrayList<>();
        TreeSet<String> documents = new TreeSet<>(before.keySet());
        documents.addAll(after.keySet());
        for (String document : documents) {
            if (!Objects.equals(before.get(document), after.get(document))) {
                changes.add(new HistoryChange(document, before.get(document), after.get(document)));
            }
        }
        return changes;
    }

    public Optional<HistoryEntry> lastDone() {
        List<HistoryEntry> entries = log.entries();
        for (int index = entries.size() - 1; index >= 0; index--) {
            if (!entries.get(index).undone()) {
                return Optional.of(entries.get(index));
            }
        }
        return Optional.empty();
    }

    public Optional<HistoryEntry> lastUndone() {
        List<HistoryEntry> entries = log.entries();
        long newest = entries.stream().filter(entry -> !entry.undone()).mapToLong(HistoryEntry::time).max().orElse(0);
        return entries.stream().filter(entry -> entry.undone() && entry.undoneAt() >= newest)
            .max(Comparator.comparingLong(HistoryEntry::undoneAt).thenComparing(Comparator.comparingLong(HistoryEntry::id).reversed()));
    }

    public Outcome<M> revert(long id, boolean undo) {
        HistoryEntry entry = log.find(id).orElse(null);
        if (entry == null) {
            return failure("gone");
        }
        if (entry.undone() == undo) {
            return failure(undo ? "already_undone" : "already_done");
        }
        M module = module(entry.module());
        if (module == null) {
            return failure("module_missing", HistoryText.module(entry.module()));
        }
        Map<String, String> before;
        Map<String, String> after = new LinkedHashMap<>();
        try {
            before = module.read();
        } catch (IOException e) {
            AxonCoreCommon.LOGGER.error("Cannot read the files of {}", module.id(), e);
            return failure("io_error");
        }
        for (HistoryChange change : entry.changes()) {
            try {
                String merged = HistoryMerge.merge(before.get(change.document()), undo ? change.after() : change.before(),
                    undo ? change.before() : change.after(), module.merging(change.document()));
                if (!Objects.equals(merged, before.get(change.document()))) {
                    after.put(change.document(), merged);
                }
            } catch (HistoryMerge.Conflict e) {
                return conflict(entry, change.document(), undo);
            }
        }
        if (!write(module, before, after)) {
            return failure("io_error");
        }
        log.setUndoneAt(entry, undo ? clock.getAsLong() : 0);
        return new Outcome<>(module, HistoryText.of(undo ? "undone" : "redone", HistoryText.title(entry.module(), entry.note())));
    }

    private static boolean write(HistoryModule module, Map<String, String> before, Map<String, String> after) {
        List<String> written = new ArrayList<>();
        try {
            for (Map.Entry<String, String> document : after.entrySet()) {
                written.add(document.getKey());
                module.write(document.getKey(), document.getValue());
            }
            return true;
        } catch (IOException e) {
            AxonCoreCommon.LOGGER.error("Cannot change the files of {}", module.id(), e);
            Collections.reverse(written);
            for (String document : written) {
                try {
                    module.write(document, before.get(document));
                } catch (IOException again) {
                    AxonCoreCommon.LOGGER.error("Cannot put {} back", document, again);
                }
            }
            return false;
        }
    }

    private Outcome<M> conflict(HistoryEntry entry, String document, boolean undo) {
        HistoryEntry blocker = null;
        for (HistoryEntry other : log.entries()) {
            if (!other.module().equals(entry.module()) || !other.touches(document)) {
                continue;
            }
            if (!other.undone() && other.id() > entry.id()) {
                blocker = other;
            } else if (!undo && blocker == null && other.undone() && other.id() < entry.id()) {
                return failure("redo_first", HistoryText.title(other.module(), other.note()));
            }
        }
        return blocker != null ? failure("undo_first", HistoryText.title(blocker.module(), blocker.note()))
            : failure("changed_outside", document);
    }

    private Outcome<M> failure(String key, Object... args) {
        return new Outcome<>(null, HistoryText.of(key, args));
    }
}
