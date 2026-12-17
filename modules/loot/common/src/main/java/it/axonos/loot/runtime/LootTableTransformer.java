package it.axonos.loot.runtime;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.axonos.loot.AxonLootCommon;
import it.axonos.loot.model.LootEditDefinition;
import it.axonos.loot.model.LootEditMode;
import it.axonos.loot.model.LootPoolDefinition;
import it.axonos.loot.storage.LootStorageManager;
import net.minecraft.core.HolderGetter;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.Set;

 
public final class LootTableTransformer {

    private static final Set<String> COMPOSITE_TYPES = Set.of("minecraft:alternatives", "minecraft:group", "minecraft:sequence");

     
    private static final Map<String, JsonObject> ORIGINALS = new ConcurrentHashMap<>();

    private LootTableTransformer() {
    }

     
    public static Optional<JsonObject> original(Identifier id) {
        return Optional.ofNullable(ORIGINALS.get(id.toString()));
    }

     
    public static void rememberOriginal(Identifier id, LootTable table, HolderGetter.Provider registries) {
        try {
            ORIGINALS.put(id.toString(), LootJson.encode(table, registries).getAsJsonObject());
        } catch (RuntimeException e) {
            AxonLootCommon.LOGGER.debug("Could not capture the original loot table {}: {}", id, e.getMessage());
        }
    }

     
    @Nullable
    public static LootTable apply(Identifier id, LootTable original, HolderGetter.Provider registries) {
        LootEditDefinition edit = LootStorageManager.snapshot().edit(id);
        return edit == null ? null : rebuild(id, original, edit, true, registries);
    }

     
    @Nullable
    public static LootTable replace(Identifier id, LootTable original, HolderGetter.Provider registries) {
        LootStorageManager.Snapshot snapshot = LootStorageManager.snapshot();
        if (snapshot.isDisabled(id)) {
            rememberOriginal(id, original, registries);
            return LootTable.EMPTY;
        }
        LootEditDefinition edit = snapshot.edit(id);
        if (edit == null || edit.isPurelyAdditive()) {
            return null;
        }
        return rebuild(id, original, edit, true, registries);
    }

     
    public static List<LootPool> additionalPools(Identifier id, Supplier<LootTable> current, HolderGetter.Provider registries) {
        LootStorageManager.Snapshot snapshot = LootStorageManager.snapshot();
        LootEditDefinition edit = snapshot.edit(id);
        if (edit == null || snapshot.isDisabled(id) || !edit.isPurelyAdditive()) {
            return List.of();
        }
        rememberOriginal(id, current.get(), registries);
        List<LootPool> pools = new ArrayList<>();
        for (LootPoolDefinition pool : edit.addPools()) {
            try {
                pools.add(LootTableCompiler.compilePool(pool, registries));
            } catch (RuntimeException e) {
                AxonLootCommon.LOGGER.error("Could not build an added pool of loot table {}", id, e);
            }
        }
        return pools;
    }

    @Nullable
    private static LootTable rebuild(Identifier id, LootTable original, LootEditDefinition edit, boolean withAdditions,
                                     HolderGetter.Provider registries) {
        try {
            JsonObject table = LootJson.encode(original, registries).getAsJsonObject();
            ORIGINALS.put(id.toString(), table.deepCopy());
            JsonArray pools;
            if (edit.mode() == LootEditMode.OVERRIDE) {
                pools = new JsonArray();
                table.remove("functions");
                table.remove("modifier");  
            } else {
                pools = table.has("pools") ? table.getAsJsonArray("pools") : new JsonArray();
                int removed = removeEntries(pools, edit.removeItems());
                if (removed > 0) {
                    AxonLootCommon.LOGGER.debug("Removed {} entr(ies) from loot table {}", removed, id);
                }
            }
            if (withAdditions) {
                for (LootPoolDefinition pool : edit.addPools()) {
                    pools.add(LootTableCompiler.compilePoolJson(pool, registries));
                }
            }
            table.add("pools", pools);
            return LootJson.decode(table, registries);
        } catch (RuntimeException e) {
            AxonLootCommon.LOGGER.error("Could not apply the AxonOS Loot edit of {}: keeping the original table", id, e);
            return null;
        }
    }

     
    public static int removeEntries(JsonArray pools, List<String> removeItems) {
        if (removeItems.isEmpty()) {
            return 0;
        }
        Set<String> items = new HashSet<>();
        Set<String> tags = new HashSet<>();
        for (String raw : removeItems) {
            String value = raw.trim();
            if (value.startsWith("#")) {
                tags.add(normalize(value.substring(1)));
            } else {
                items.add(normalize(value));
            }
        }
        int removed = 0;
        for (JsonElement pool : pools) {
            if (pool.isJsonObject() && pool.getAsJsonObject().has("entries")) {
                removed += filter(pool.getAsJsonObject().getAsJsonArray("entries"), items, tags);
            }
        }
        return removed;
    }

    private static int filter(JsonArray entries, Set<String> items, Set<String> tags) {
        int removed = 0;
        for (int i = entries.size() - 1; i >= 0; i--) {
            if (!entries.get(i).isJsonObject()) {
                continue;
            }
            JsonObject entry = entries.get(i).getAsJsonObject();
            String type = normalize(string(entry, "type"));
            String name = normalize(entryId(entry, type.equals("minecraft:tag")));
            if ((type.equals("minecraft:item") && items.contains(name)) || (type.equals("minecraft:tag") && tags.contains(name))) {
                entries.remove(i);
                removed++;
            } else if (COMPOSITE_TYPES.contains(type) && entry.has("children") && entry.get("children").isJsonArray()) {
                removed += filter(entry.getAsJsonArray("children"), items, tags);
            }
        }
        return removed;
    }

     
    private static String entryId(JsonObject entry, boolean tag) {
        if (tag) {
            String items = string(entry, "items");
            if (!items.isEmpty()) {
                return items.startsWith("#") ? items.substring(1) : items;
            }
        }
        return string(entry, "name");
    }

    private static String string(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }

     
    static String normalize(String id) {
        String value = id.trim().toLowerCase(Locale.ROOT);
        return value.isEmpty() || value.contains(":") ? value : "minecraft:" + value;
    }
}
