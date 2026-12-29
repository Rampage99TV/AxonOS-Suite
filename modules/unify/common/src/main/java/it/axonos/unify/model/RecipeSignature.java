package it.axonos.unify.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;


public final class RecipeSignature {

    private static final Set<String> IGNORED = Set.of("group", "category", "show_notification", "conditions", "neoforge:conditions",
        "fabric:load_conditions", "experience", "xp");
    private static final Set<String> COOKING = Set.of("minecraft:smelting", "minecraft:blasting", "minecraft:smoking", "minecraft:campfire_cooking");
    private static final Set<String> SINGLE_INGREDIENT = Set.of("minecraft:smelting", "minecraft:blasting", "minecraft:smoking",
        "minecraft:campfire_cooking", "minecraft:stonecutting");

    private RecipeSignature() {
    }

    public static String of(JsonObject recipe) {
        String type = typeOf(recipe);
        try {
            if (type.equals("minecraft:crafting_shaped")) {
                return shaped(recipe);
            }
            if (type.equals("minecraft:crafting_shapeless")) {
                List<String> ingredients = new ArrayList<>();
                recipe.getAsJsonArray("ingredients").forEach(ingredient -> ingredients.add(canonical(ingredient)));
                return shapeless(ingredients, recipe);
            }
        } catch (RuntimeException e) {
            return canonical(recipe);
        }
        if (COOKING.contains(type)) {
            JsonObject copy = recipe.deepCopy();
            copy.remove("cookingtime");
            return canonical(copy);
        }
        return canonical(recipe);
    }

    public static boolean isNoop(JsonObject recipe, Unification unification) {
        String type = typeOf(recipe);
        JsonElement ingredient = null;
        if (type.equals("minecraft:crafting_shapeless") && recipe.get("ingredients") instanceof JsonArray list && list.size() == 1) {
            ingredient = list.get(0);
        } else if (SINGLE_INGREDIENT.contains(type)) {
            ingredient = recipe.get("ingredient");
        }
        String tag = tagOf(ingredient);
        String chosen = tag == null ? null : unification.chosenOf(tag);
        JsonElement result = recipe.get("result");
        if (chosen == null || result == null) {
            return false;
        }
        if (result instanceof JsonObject object) {
            if (object.has("components") || object.has("count") && object.get("count").getAsInt() != 1) {
                return false;
            }
            result = object.has("id") ? object.get("id") : object.get("item");
        }
        return result instanceof JsonPrimitive primitive && primitive.getAsString().equals(chosen);
    }

    private static String tagOf(JsonElement ingredient) {
        if (ingredient instanceof JsonObject object && object.has("tag") && object.size() == 1) {
            return object.get("tag").getAsString();
        }
        if (ingredient instanceof JsonPrimitive primitive && primitive.getAsString().startsWith("#")) {
            return primitive.getAsString().substring(1);
        }
        return null;
    }

    private static String shaped(JsonObject recipe) {
        JsonObject key = recipe.getAsJsonObject("key");
        List<String> rows = new ArrayList<>();
        recipe.getAsJsonArray("pattern").forEach(row -> rows.add(row.getAsString()));
        List<String> cells = new ArrayList<>();
        StringBuilder grid = new StringBuilder("shaped");
        for (String row : rows) {
            grid.append('/');
            for (char symbol : row.toCharArray()) {
                String cell = symbol == ' ' ? "" : canonical(key.get(String.valueOf(symbol)));
                cells.add(cell);
                grid.append(cell).append(';');
            }
        }
        boolean full = cells.size() == 9 || cells.size() == 1;
        if (full && cells.stream().distinct().count() == 1) {
            return shapeless(cells, recipe);
        }
        return grid + ">" + canonical(recipe.get("result"));
    }

    private static String shapeless(List<String> ingredients, JsonObject recipe) {
        return "shapeless" + ingredients.stream().sorted().toList() + ">" + canonical(recipe.get("result"));
    }

    private static String typeOf(JsonObject recipe) {
        String type = recipe.has("type") && recipe.get("type").isJsonPrimitive() ? recipe.get("type").getAsString() : "";
        return type.contains(":") ? type : "minecraft:" + type;
    }

    private static String canonical(JsonElement element) {
        if (element instanceof JsonObject object) {
            Map<String, String> sorted = new TreeMap<>();
            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                boolean single = entry.getKey().equals("count") && entry.getValue() instanceof JsonPrimitive count
                    && count.isNumber() && count.getAsDouble() == 1;
                if (!IGNORED.contains(entry.getKey()) && !single) {
                    sorted.put(entry.getKey(), canonical(entry.getValue()));
                }
            }
            return sorted.toString();
        }
        if (element instanceof JsonArray array) {
            List<String> parts = new ArrayList<>();
            array.forEach(part -> parts.add(canonical(part)));
            return parts.toString();
        }
        return String.valueOf(element);
    }
}
