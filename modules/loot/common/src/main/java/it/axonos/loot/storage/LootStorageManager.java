package it.axonos.loot.storage;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import it.axonos.core.config.AxonConfigManager;
import it.axonos.loot.AxonLootCommon;
import it.axonos.loot.model.LootEditDefinition;
import it.axonos.loot.model.LootEditMode;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;


public final class LootStorageManager {

    public static final String MODIFIERS_DIR = "modifiers";
    public static final String OVERRIDES_DIR = "overrides";
    public static final String DISABLED_FILE = "disabled.json";

    @Nullable
    private static volatile Snapshot snapshot;

    private LootStorageManager() {
    }


    public record Snapshot(Map<String, LootEditDefinition> edits, Set<String> disabled) {

        public static final Snapshot EMPTY = new Snapshot(Map.of(), Set.of());

        @Nullable
        public LootEditDefinition edit(ResourceLocation table) {
            return edits.get(table.toString());
        }

        public boolean isDisabled(ResourceLocation table) {
            return disabled.contains(table.toString());
        }

        public boolean isEmpty() {
            return edits.isEmpty() && disabled.isEmpty();
        }
    }

    public static Path rootDir() {
        return AxonConfigManager.moduleDir(AxonLootCommon.CONFIG_NAME);
    }


    public static String fileName(ResourceLocation table) {
        return table.getNamespace() + "__" + table.getPath().replace('/', '_') + ".json";
    }


    public static Path editFile(ResourceLocation table, LootEditMode mode) {
        return rootDir().resolve(mode == LootEditMode.OVERRIDE ? OVERRIDES_DIR : MODIFIERS_DIR).resolve(fileName(table));
    }


    public static Snapshot snapshot() {
        Snapshot current = snapshot;
        if (current == null) {
            synchronized (LootStorageManager.class) {
                current = snapshot;
                if (current == null) {
                    current = load();
                    snapshot = current;
                    if (!current.isEmpty()) {
                        AxonLootCommon.LOGGER.info("{}: applying {} loot table edit(s) and {} disabled table(s)",
                            AxonLootCommon.MOD_NAME, current.edits().size(), current.disabled().size());
                    }
                }
            }
        }
        return current;
    }


    public static void invalidate() {
        snapshot = null;
    }


    public static Snapshot readNow() {
        return load();
    }

    private static Snapshot load() {
        Map<String, LootEditDefinition> edits = new HashMap<>();

        readEdits(rootDir().resolve(MODIFIERS_DIR), LootEditMode.MODIFY, edits);
        readEdits(rootDir().resolve(OVERRIDES_DIR), LootEditMode.OVERRIDE, edits);
        Set<String> disabled = readDisabled();
        return new Snapshot(Collections.unmodifiableMap(edits), Collections.unmodifiableSet(disabled));
    }

    private static void readEdits(Path dir, LootEditMode mode, Map<String, LootEditDefinition> into) {
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> files = Files.list(dir)) {
            files.filter(file -> file.getFileName().toString().endsWith(".json")).sorted().forEach(file -> {
                LootEditDefinition definition = readEdit(file);
                if (definition == null) {
                    return;
                }
                ResourceLocation table = ResourceLocation.tryParse(definition.targetTable == null ? "" : definition.targetTable.trim());
                if (table == null) {
                    AxonLootCommon.LOGGER.warn("Ignoring {}: invalid or missing targetTable", file);
                    return;
                }
                definition.targetTable = table.toString();
                definition.mode = mode;
                into.put(definition.targetTable, definition);
            });
        } catch (IOException e) {
            AxonLootCommon.LOGGER.error("Could not list {}", dir, e);
        }
    }

    @Nullable
    private static LootEditDefinition readEdit(Path file) {
        JsonElement json = AxonConfigManager.readJson(file).orElse(null);
        if (json == null || !json.isJsonObject()) {
            return null;
        }
        try {
            LootEditDefinition definition = AxonConfigManager.GSON.fromJson(json, LootEditDefinition.class);
            if (definition.schemaVersion > LootEditDefinition.SCHEMA_VERSION) {
                AxonLootCommon.LOGGER.warn("{} uses schemaVersion {} (this AxonOS Loot knows {}): reading it anyway",
                    file, definition.schemaVersion, LootEditDefinition.SCHEMA_VERSION);
            }
            return definition;
        } catch (JsonParseException | IllegalStateException | NumberFormatException e) {
            AxonLootCommon.LOGGER.error("Ignoring malformed loot edit {}: {}", file, e.getMessage());
            return null;
        }
    }

    private static Set<String> readDisabled() {
        Set<String> disabled = new TreeSet<>();
        AxonConfigManager.readJson(rootDir().resolve(DISABLED_FILE)).ifPresent(json -> {
            if (!json.isJsonArray()) {
                AxonLootCommon.LOGGER.warn("Ignoring {}: expected a JSON array of loot table ids", DISABLED_FILE);
                return;
            }
            for (JsonElement element : json.getAsJsonArray()) {
                ResourceLocation id = element.isJsonPrimitive() ? ResourceLocation.tryParse(element.getAsString().trim()) : null;
                if (id != null) {
                    disabled.add(id.toString());
                }
            }
        });
        return disabled;
    }


    public static Path save(LootEditDefinition definition) throws IOException {
        ResourceLocation table = ResourceLocation.parse(definition.targetTable);
        definition.schemaVersion = LootEditDefinition.SCHEMA_VERSION;
        Path file = editFile(table, definition.mode());
        AxonConfigManager.writeJson(file, AxonConfigManager.GSON.toJsonTree(definition));
        LootEditMode other = definition.mode() == LootEditMode.OVERRIDE ? LootEditMode.MODIFY : LootEditMode.OVERRIDE;
        Files.deleteIfExists(editFile(table, other));
        invalidate();
        return file;
    }


    public static boolean delete(ResourceLocation table) throws IOException {
        boolean deleted = Files.deleteIfExists(editFile(table, LootEditMode.MODIFY));
        deleted |= Files.deleteIfExists(editFile(table, LootEditMode.OVERRIDE));
        invalidate();
        return deleted;
    }


    public static void setDisabled(ResourceLocation table, boolean disabled) throws IOException {
        Set<String> ids = new TreeSet<>(readNow().disabled());
        boolean changed = disabled ? ids.add(table.toString()) : ids.remove(table.toString());
        if (!changed) {
            return;
        }
        JsonArray array = new JsonArray();
        ids.forEach(array::add);
        AxonConfigManager.writeJson(rootDir().resolve(DISABLED_FILE), array);
        invalidate();
    }
}
