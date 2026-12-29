package it.axonos.unify.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;


public final class RecipeRewriter {

    public enum Mode {
        INGREDIENTS_TO_TAGS,
        ITEMS_ONLY
    }

    private enum Side {
        UNKNOWN,
        INPUT,
        OUTPUT
    }

    private static final Set<String> SKIPPED = Set.of("type", "fabric:type", "category", "group", "tag", "fluid", "fluids", "chemical", "block",
        "blocks", "blockstate", "state", "name", "biome", "biomes", "dimension", "dimensions", "conditions", "neoforge:conditions",
        "fabric:load_conditions", "subtracted", "pattern");
    private static final Set<String> INPUT_KEYS = Set.of("key", "template", "base", "addition", "additions", "tool", "catalyst", "reagent");
    private static final Set<String> SEPARATE_INGREDIENTS = Set.of("ingredients", "inputs", "additions");

    private final Unification unification;
    private final Mode mode;
    private final boolean stringIngredients;
    private boolean touched;

    private RecipeRewriter(Unification unification, Mode mode, boolean stringIngredients) {
        this.unification = unification;
        this.mode = mode;
        this.stringIngredients = stringIngredients;
    }

    public record Result(JsonObject json, boolean touched) {
    }

    public static Result rewrite(JsonObject recipe, Unification unification, Mode mode, boolean stringIngredients) {
        RecipeRewriter rewriter = new RecipeRewriter(unification, mode, stringIngredients);
        JsonObject json = rewriter.object(recipe, Side.UNKNOWN);
        return new Result(json, rewriter.touched);
    }

    private JsonObject object(JsonObject source, Side side) {
        JsonObject result = new JsonObject();
        boolean custom = source.has("type") || source.has("fabric:type");
        for (Map.Entry<String, JsonElement> entry : source.entrySet()) {
            String key = entry.getKey();
            JsonElement value = entry.getValue();
            String lower = key.toLowerCase(Locale.ROOT);
            if (lower.equals("tag") && isString(value)) {
                String chosen = unification.chosenOf(value.getAsString());
                touched |= chosen != null;
                if (chosen != null && side == Side.OUTPUT && !source.has("item") && !source.has("id") && mode == Mode.INGREDIENTS_TO_TAGS) {
                    result.addProperty("item", chosen);
                } else {
                    result.add(key, value);
                }
            } else if (SKIPPED.contains(lower)) {
                result.add(key, value);
            } else if (lower.equals("item") && isString(value) && side == Side.INPUT && !custom && !source.has("tag")
                && mode == Mode.INGREDIENTS_TO_TAGS && unification.tagOf(value.getAsString()) != null) {
                touched = true;
                result.addProperty("tag", unification.tagOf(value.getAsString()));
            } else {
                result.add(key, element(value, sideOf(lower, side), lower));
            }
        }
        return result;
    }

    private JsonElement element(JsonElement value, Side side, String key) {
        if (value instanceof JsonObject object) {
            return object(object, side);
        }
        if (value instanceof JsonArray array) {
            return array(array, side, key);
        }
        return isString(value) ? string(value.getAsString(), side, key) : value;
    }

    private JsonElement array(JsonArray array, Side side, String key) {
        boolean alternatives = side == Side.INPUT && stringIngredients && !SEPARATE_INGREDIENTS.contains(key)
            && !array.isEmpty() && array.asList().stream().allMatch(RecipeRewriter::isString);
        if (alternatives) {
            return alternatives(array);
        }
        JsonArray result = new JsonArray();
        for (JsonElement entry : array) {
            result.add(element(entry, side, entry instanceof JsonArray ? "" : key));
        }
        return result;
    }

    private JsonElement alternatives(JsonArray array) {
        Set<String> tags = new HashSet<>();
        Set<String> seen = new HashSet<>();
        JsonArray items = new JsonArray();
        for (JsonElement entry : array) {
            String item = entry.getAsString();
            tags.add(String.valueOf(unification.tagOf(item)));
            String replaced = replace(item);
            if (seen.add(replaced)) {
                items.add(replaced);
            }
        }
        String only = tags.size() == 1 ? tags.iterator().next() : "null";
        if (mode == Mode.INGREDIENTS_TO_TAGS && !only.equals("null")) {
            return new JsonPrimitive("#" + only);
        }
        return items;
    }

    private JsonElement string(String value, Side side, String key) {
        if (value.startsWith("#")) {
            touched |= unification.chosenOf(value.substring(1)) != null;
            return new JsonPrimitive(value);
        }
        if (side == Side.INPUT && stringIngredients && mode == Mode.INGREDIENTS_TO_TAGS && !key.equals("id") && unification.tagOf(value) != null) {
            touched = true;
            return new JsonPrimitive("#" + unification.tagOf(value));
        }
        return new JsonPrimitive(replace(value));
    }

    private String replace(String item) {
        touched |= unification.tagOf(item) != null;
        return unification.replace(item);
    }

    private static Side sideOf(String key, Side inherited) {
        if (key.contains("result") || key.contains("output") || key.contains("product") || key.contains("secondar") || key.contains("slag")) {
            return Side.OUTPUT;
        }
        if (key.contains("ingredient") || key.contains("input") || INPUT_KEYS.contains(key)) {
            return Side.INPUT;
        }
        return inherited;
    }

    private static boolean isString(JsonElement element) {
        return element instanceof JsonPrimitive primitive && primitive.isString();
    }
}
