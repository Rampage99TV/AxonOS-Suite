package it.axonos.loot.sim;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.axonos.loot.runtime.LootJson;
import it.axonos.loot.runtime.LootTableTransformer;
import it.axonos.loot.AxonLootCommon;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.world.level.storage.loot.LootTable;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

 
public final class LootTableInspector {

    private static final Set<String> COMPOSITE_TYPES = Set.of("minecraft:alternatives", "minecraft:group", "minecraft:sequence");

    private LootTableInspector() {
    }

     
    public static List<Identifier> tableIds(MinecraftServer server) {
        return server.reloadableRegistries().lookup().lookupOrThrow(Registries.LOOT_TABLE).listElementIds()
            .map(ResourceKey::identifier).sorted().toList();
    }

     
    public static LootTableView inspect(MinecraftServer server, Identifier id) {
        ReloadableServerRegistries.Holder registries = server.reloadableRegistries();
        LootTable table = registries.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
        return inspect(id, table, registries.lookup());
    }

     
    public static LootTableView inspectJson(Identifier id, JsonObject table) {
        try {
            return new LootTableView(id.toString(), LootCategory.of(id), readPools(table));
        } catch (RuntimeException e) {
            AxonLootCommon.LOGGER.warn("Could not inspect loot table {}: {}", id, e.getMessage());
            return new LootTableView(id.toString(), LootCategory.of(id), List.of());
        }
    }

    public static LootTableView inspect(Identifier id, LootTable table, HolderLookup.Provider registries) {
        LootCategory category = LootCategory.of(id);
        try {
            JsonElement json = LootJson.encode(table, registries);
            return new LootTableView(id.toString(), category, readPools(json.getAsJsonObject()));
        } catch (RuntimeException e) {
            AxonLootCommon.LOGGER.warn("Could not inspect loot table {}: {}", id, e.getMessage());
            return new LootTableView(id.toString(), category, List.of());
        }
    }

    private static List<LootTableView.Pool> readPools(JsonObject table) {
        List<LootTableView.Pool> pools = new ArrayList<>();
        JsonArray array = table.has("pools") && table.get("pools").isJsonArray() ? table.getAsJsonArray("pools") : new JsonArray();
        for (JsonElement element : array) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject pool = element.getAsJsonObject();
            float[] rolls = range(pool.get("rolls"), 1);
            float[] bonus = range(pool.get("bonus_rolls"), 0);
            Conditions conditions = conditions(pool);
            boolean custom = conditions.custom || !modifiers(pool).isEmpty();
            List<LootTableView.Entry> entries = new ArrayList<>();
            if (pool.has("entries") && pool.get("entries").isJsonArray()) {
                readEntries(pool.getAsJsonArray("entries"), entries);
            }
            pools.add(new LootTableView.Pool(string(pool, "name"), Math.round(rolls[0]), Math.round(rolls[1]), bonus[1],
                conditions.chance, conditions.killedByPlayer, custom, false, List.copyOf(entries)));
        }
        return List.copyOf(pools);
    }

    private static void readEntries(JsonArray array, List<LootTableView.Entry> into) {
        for (JsonElement element : array) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject entry = element.getAsJsonObject();
            String type = normalize(string(entry, "type"));
            if (COMPOSITE_TYPES.contains(type) && entry.has("children") && entry.get("children").isJsonArray()) {
                JsonArray children = entry.getAsJsonArray("children");
                if (type.equals("minecraft:alternatives") && !children.isEmpty()) {
                     
                    JsonArray first = new JsonArray();
                    first.add(children.get(0));
                    readEntries(first, into);
                } else {
                    readEntries(children, into);
                }
                continue;
            }
            LootTableView.Kind kind = switch (type) {
                case "minecraft:item" -> LootTableView.Kind.ITEM;
                case "minecraft:tag" -> LootTableView.Kind.TAG;
                case "minecraft:empty" -> LootTableView.Kind.EMPTY;
                case "minecraft:loot_table" -> LootTableView.Kind.TABLE;
                default -> LootTableView.Kind.CUSTOM;
            };
            String id = switch (kind) {
                case ITEM -> normalize(string(entry, "name"));
                case TAG -> normalize(LootTableTransformer.tagName(entry));
                case TABLE -> entry.get("value") != null && entry.get("value").isJsonPrimitive() ? entry.get("value").getAsString() : "inline";
                case EMPTY -> "minecraft:empty";
                case CUSTOM -> type;
            };
            int weight = entry.has("weight") ? entry.get("weight").getAsInt() : 1;
            Conditions conditions = conditions(entry);
            float[] count = {1, 1};
            float looting = 0;
            boolean custom = conditions.custom || kind == LootTableView.Kind.CUSTOM;
            for (JsonElement fn : modifiers(entry)) {
                if (!fn.isJsonObject()) {
                    custom = true;  
                    continue;
                }
                JsonObject function = fn.getAsJsonObject();
                String fnType = normalize(typeOf(function, "function"));
                boolean conditional = !conditionList(function).isEmpty();
                if (fnType.equals("minecraft:set_count") && !conditional && !bool(function, "add")) {
                    count = range(function.get("count"), 1);
                } else if (fnType.equals("minecraft:enchanted_count_increase") && !conditional
                    && normalize(string(function, "enchantment")).equals("minecraft:looting")) {
                    looting = range(function.get("count"), 0)[1];
                } else {
                    custom = true;  
                }
            }
            into.add(new LootTableView.Entry(kind, id, weight, Math.round(count[0]), Math.round(count[1]), conditions.chance,
                conditions.killedByPlayer, looting, custom));
        }
    }

    private record Conditions(float chance, boolean killedByPlayer, boolean custom) {
    }

    private static Conditions conditions(JsonObject owner) {
        float chance = 1;
        boolean killedByPlayer = false;
        boolean custom = false;
        for (JsonElement element : conditionList(owner)) {
            if (!element.isJsonObject()) {
                custom = true;  
                continue;
            }
            JsonObject condition = element.getAsJsonObject();
            switch (normalize(typeOf(condition, "condition"))) {
                case "minecraft:random_chance" -> chance *= average(range(condition.get("chance"), 1));
                case "minecraft:random_chance_with_enchanted_bonus" ->
                    chance *= condition.has("unenchanted_chance") ? condition.get("unenchanted_chance").getAsFloat() : 1;
                case "minecraft:killed_by_player" -> killedByPlayer = true;
                default -> custom = true;
            }
        }
        return new Conditions(chance, killedByPlayer, custom);
    }

     
    static List<JsonElement> modifiers(JsonObject owner) {
        List<JsonElement> result = new ArrayList<>();
        addModifiers(owner.get("modifier"), result);
        if (owner.has("functions") && owner.get("functions").isJsonArray() && !owner.has("type")) {
            owner.getAsJsonArray("functions").forEach(result::add);
        }
        return result;
    }

    private static void addModifiers(@Nullable JsonElement value, List<JsonElement> into) {
        if (value == null || value.isJsonNull()) {
            return;
        }
        if (value.isJsonArray()) {
            value.getAsJsonArray().forEach(element -> addModifiers(element, into));
        } else if (value.isJsonObject() && normalize(typeOf(value.getAsJsonObject(), "function")).equals("minecraft:sequence")
            && conditionList(value.getAsJsonObject()).isEmpty() && value.getAsJsonObject().has("functions")) {
            addModifiers(value.getAsJsonObject().get("functions"), into);
        } else {
            into.add(value);
        }
    }

     
    static List<JsonElement> conditionList(JsonObject owner) {
        List<JsonElement> result = new ArrayList<>();
        addConditions(owner.get("condition"), result);
        if (owner.has("conditions") && owner.get("conditions").isJsonArray()) {
            owner.getAsJsonArray("conditions").forEach(element -> addConditions(element, result));
        }
        return result;
    }

    private static void addConditions(@Nullable JsonElement value, List<JsonElement> into) {
        if (value == null || value.isJsonNull()) {
            return;
        }
        if (value.isJsonArray()) {
            value.getAsJsonArray().forEach(element -> addConditions(element, into));
        } else if (value.isJsonObject() && normalize(typeOf(value.getAsJsonObject(), "condition")).equals("minecraft:all_of")
            && value.getAsJsonObject().has("terms")) {
            addConditions(value.getAsJsonObject().get("terms"), into);
        } else {
            into.add(value);
        }
    }

     
    private static String typeOf(JsonObject object, String legacyKey) {
        String type = string(object, "type");
        return type.isEmpty() ? string(object, legacyKey) : type;
    }

     
    static float[] range(JsonElement provider, float fallback) {
        if (provider == null || provider.isJsonNull()) {
            return new float[]{fallback, fallback};
        }
        if (provider.isJsonPrimitive() && provider.getAsJsonPrimitive().isNumber()) {
            float value = provider.getAsFloat();
            return new float[]{value, value};
        }
        if (!provider.isJsonObject()) {
            return new float[]{fallback, fallback};
        }
        JsonObject object = provider.getAsJsonObject();
        String type = object.has("type") ? normalize(string(object, "type")) : (object.has("value") ? "minecraft:constant" : "minecraft:uniform");
        return switch (type) {
            case "minecraft:constant" -> range(object.get("value"), fallback);
            case "minecraft:uniform" -> new float[]{range(object.get("min"), fallback)[0], range(object.get("max"), fallback)[1]};
            case "minecraft:binomial" -> new float[]{0, range(object.get("n"), fallback)[1]};
            default -> new float[]{fallback, fallback};
        };
    }

    private static float average(float[] range) {
        return (range[0] + range[1]) / 2;
    }

    private static String string(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }

    private static boolean bool(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsBoolean();
    }

    private static String normalize(String id) {
        String value = id.trim().toLowerCase(Locale.ROOT);
        return value.isEmpty() || value.contains(":") ? value : "minecraft:" + value;
    }
}
