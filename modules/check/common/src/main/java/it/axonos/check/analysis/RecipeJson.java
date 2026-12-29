package it.axonos.check.analysis;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;


public final class RecipeJson {

    public record Outputs(Set<String> items, Set<String> tags) {
    }

    private enum Side {
        INPUT,
        OUTPUT,
        NEUTRAL
    }

    private static final Pattern OUTPUT = Pattern.compile(".*(result|output|product|secondar|slag|drops?$|extras?$).*");
    private static final Pattern INPUT =
        Pattern.compile(".*(input|ingredient|catalyst|template|addition|pattern|condition|container|tool|consume|requires?).*|base|key|mold");
    private static final Pattern NOISE =
        Pattern.compile("type|group|category|show_notification|experience|xp|.*time|duration|energy.*|power|ticks|.*conditions");
    private static final Set<String> ID_KEYS = Set.of("id", "item", "items", "name", "stack");
    private static final Pattern ID = Pattern.compile("#?[a-z0-9_.-]+:[a-z0-9_./-]+");

    private RecipeJson() {
    }

    private static Side side(String key, Side parent) {
        String name = key.toLowerCase(java.util.Locale.ROOT);
        if (OUTPUT.matcher(name).matches()) {
            return Side.OUTPUT;
        }
        return INPUT.matcher(name).matches() ? Side.INPUT : parent;
    }

    public static Outputs outputs(JsonObject recipe) {
        Outputs found = new Outputs(new LinkedHashSet<>(), new LinkedHashSet<>());
        collect(recipe, "", Side.NEUTRAL, Side.OUTPUT, found);
        if (found.items().isEmpty() && found.tags().isEmpty()) {
            collect(recipe, "", Side.NEUTRAL, Side.NEUTRAL, found);
        }
        return found;
    }

    private static void collect(JsonElement json, String key, Side side, Side wanted, Outputs into) {
        if (json.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject().entrySet()) {
                if (!entry.getKey().equals("components") && !entry.getKey().equals("type")) {
                    collect(entry.getValue(), entry.getKey(), side(entry.getKey(), side), wanted, into);
                }
            }
        } else if (json.isJsonArray()) {
            for (JsonElement element : json.getAsJsonArray()) {
                collect(element, key, side, wanted, into);
            }
        } else if (side == wanted && json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            String text = json.getAsString();
            boolean tagKey = key.equals("tag");
            if (!ID.matcher(text).matches() || !tagKey && !ID_KEYS.contains(key) && !OUTPUT.matcher(key).matches()) {
                return;
            }
            if (tagKey || text.startsWith("#")) {
                into.tags().add(text.startsWith("#") ? text.substring(1) : text);
            } else {
                into.items().add(text);
            }
        }
    }

    public static String inputKey(JsonObject recipe) {
        return canonical(strip(recipe, false)).toString();
    }

    public static String outputKey(JsonObject recipe) {
        return canonical(strip(recipe, true)).toString();
    }

    private static JsonObject strip(JsonObject recipe, boolean outputs) {
        JsonObject result = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : recipe.entrySet()) {
            if (!NOISE.matcher(entry.getKey().toLowerCase(java.util.Locale.ROOT)).matches()
                && (side(entry.getKey(), Side.INPUT) == Side.OUTPUT) == outputs) {
                result.add(entry.getKey(), entry.getValue());
            }
        }
        return result;
    }

    private static JsonElement canonical(JsonElement json) {
        if (json.isJsonObject()) {
            Map<String, JsonElement> sorted = new TreeMap<>();
            json.getAsJsonObject().entrySet().forEach(entry -> sorted.put(entry.getKey(),
                entry.getKey().equals("pattern") ? entry.getValue() : canonical(entry.getValue())));
            JsonObject result = new JsonObject();
            sorted.forEach(result::add);
            return result;
        }
        if (json.isJsonArray()) {
            JsonArray result = new JsonArray();
            json.getAsJsonArray().asList().stream().map(RecipeJson::canonical)
                .sorted(java.util.Comparator.comparing(JsonElement::toString)).forEach(result::add);
            return result;
        }
        return json;
    }

    public static boolean hasSpecialIngredients(JsonObject recipe) {
        for (String key : List.of("ingredients", "ingredient", "key", "base", "addition", "template")) {
            JsonElement value = recipe.get(key);
            if (value != null && isSpecial(value)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isSpecial(JsonElement json) {
        if (json.isJsonArray()) {
            return json.getAsJsonArray().asList().stream().anyMatch(RecipeJson::isSpecial);
        }
        if (!json.isJsonObject()) {
            return false;
        }
        for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject().entrySet()) {
            String key = entry.getKey();
            if (key.equals("type") || key.equals("components") || key.contains(":") || isSpecial(entry.getValue())) {
                return true;
            }
        }
        return false;
    }
}
