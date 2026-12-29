package it.axonos.loot.sim;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.axonos.loot.runtime.LootJson;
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
            boolean custom = conditions.custom || !functions(pool).isEmpty();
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
                case ITEM, TAG -> normalize(entryId(entry, kind == LootTableView.Kind.TAG));
                case TABLE -> entry.get("value") != null && entry.get("value").isJsonPrimitive() ? entry.get("value").getAsString() : "inline";
                case EMPTY -> "minecraft:empty";
                case CUSTOM -> type;
            };
            int weight = entry.has("weight") ? entry.get("weight").getAsInt() : 1;
            Conditions conditions = conditions(entry);
            float[] count = {1, 1};
            float looting = 0;
            boolean custom = conditions.custom || kind == LootTableView.Kind.CUSTOM;
            {
                for (JsonObject function : functions(entry)) {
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
        {
            for (JsonObject condition : conditionList(owner)) {
                switch (normalize(typeOf(condition, "condition"))) {
                    case "minecraft:random_chance" -> chance *= average(range(condition.get("chance"), 1));
                    case "minecraft:random_chance_with_enchanted_bonus" ->
                        chance *= condition.has("unenchanted_chance") ? condition.get("unenchanted_chance").getAsFloat() : 1;
                    case "minecraft:killed_by_player" -> killedByPlayer = true;
                    default -> custom = true;
                }
            }
        }
        return new Conditions(chance, killedByPlayer, custom);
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

     
    static List<JsonObject> functions(JsonObject owner) {
        if (owner.has("modifier")) {
            return flatten(owner.get("modifier"), "minecraft:sequence", "functions");
        }
        return flatten(owner.get("functions"), "minecraft:sequence", "functions");
    }

     
    static List<JsonObject> conditionList(JsonObject owner) {
        return flatten(owner.has("condition") ? owner.get("condition") : owner.get("conditions"), "minecraft:all_of", "terms");
    }

     
    static String typeOf(JsonObject object, String legacyKey) {
        String type = string(object, "type");
        return type.isEmpty() ? string(object, legacyKey) : type;
    }

    private static List<JsonObject> flatten(@Nullable JsonElement element, String groupType, String groupKey) {
        List<JsonObject> out = new ArrayList<>();
        if (element == null || element.isJsonNull()) {
            return out;
        }
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                out.addAll(flatten(child, groupType, groupKey));
            }
        } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            boolean plainGroup = normalize(string(object, "type")).equals(groupType) && object.has(groupKey)
                && !object.has("condition") && !object.has("conditions");
            if (plainGroup) {
                out.addAll(flatten(object.get(groupKey), groupType, groupKey));
            } else {
                out.add(object);
            }
        } else if (element.isJsonPrimitive()) {
            JsonObject reference = new JsonObject();
            reference.addProperty("type", element.getAsString());
            out.add(reference);
        }
        return out;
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

    private static boolean bool(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsBoolean();
    }

    private static String normalize(String id) {
        String value = id.trim().toLowerCase(Locale.ROOT);
        return value.isEmpty() || value.contains(":") ? value : "minecraft:" + value;
    }
}
