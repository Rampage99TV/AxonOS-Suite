package it.axonos.core.history;

import it.axonos.core.AxonCoreCommon;
import it.axonos.core.config.AxonConfigManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;


public final class HistoryLog {

    public static final int LIMIT = 200;

    private final Path directory;
    private final List<HistoryEntry> entries = new ArrayList<>();
    private boolean loaded;

    public HistoryLog(Path directory) {
        this.directory = directory;
    }

    private Path file(long id) {
        return directory.resolve(String.format("%08d.json", id));
    }

    private void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        if (!Files.isDirectory(directory)) {
            return;
        }
        try (Stream<Path> files = Files.list(directory)) {
            files.filter(path -> path.getFileName().toString().endsWith(".json")).forEach(path ->
                AxonConfigManager.readJson(path).ifPresent(json -> {
                    try {
                        entries.add(HistoryEntry.fromJson(json));
                    } catch (RuntimeException e) {
                        AxonCoreCommon.LOGGER.warn("Ignoring malformed history entry {}: {}", path, e.getMessage());
                    }
                }));
        } catch (IOException e) {
            AxonCoreCommon.LOGGER.error("Cannot read the history in {}", directory, e);
        }
        entries.sort(Comparator.comparingLong(HistoryEntry::id));
    }

    public synchronized List<HistoryEntry> entries() {
        load();
        return List.copyOf(entries);
    }

    public synchronized Optional<HistoryEntry> find(long id) {
        load();
        return entries.stream().filter(entry -> entry.id() == id).findFirst();
    }

    public synchronized void add(long time, String module, String author, HistoryNote note, List<HistoryChange> changes) {
        load();
        long id = entries.isEmpty() ? 1 : entries.get(entries.size() - 1).id() + 1;
        HistoryEntry entry = new HistoryEntry(id, time, module, author, note, List.copyOf(changes), 0);
        entries.add(entry);
        store(entry);
        while (entries.size() > LIMIT) {
            HistoryEntry oldest = entries.remove(0);
            try {
                Files.deleteIfExists(file(oldest.id()));
            } catch (IOException e) {
                AxonCoreCommon.LOGGER.warn("Cannot delete the old history entry {}", oldest.id(), e);
            }
        }
    }

    public synchronized void setUndoneAt(HistoryEntry entry, long moment) {
        load();
        HistoryEntry updated = entry.withUndoneAt(moment);
        entries.replaceAll(known -> known.id() == entry.id() ? updated : known);
        store(updated);
    }

    private void store(HistoryEntry entry) {
        try {
            AxonConfigManager.writeJson(file(entry.id()), entry.toJson());
        } catch (IOException e) {
            AxonCoreCommon.LOGGER.error("Cannot save the history entry {}", entry.id(), e);
        }
    }
}
