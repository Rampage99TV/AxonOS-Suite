package it.axonos.items.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;


public final class RecipeJson {

    private static final List<String> OUTPUT_LISTS = List.of("results", "result", "outputs", "output", "itemResults", "itemOutputs", "item_outputs");
    private static final List<String> EXTRA_LISTS = List.of("secondaries", "byproducts", "secondary_outputs", "extra_outputs");
    private static final List<String> STACK_KEYS = List.of("id", "item", "stack", "output", "result");

    private RecipeJson() {
    }

    public static JsonElement withoutExtraOutputs(JsonElement recipe, Predicate<String> disabled) {
        if (!recipe.isJsonObject()) {
            return recipe;
        }
        JsonObject result = recipe.getAsJsonObject();
        for (String key : OUTPUT_LISTS) {
            result = strip(result, key, true, disabled);
        }
        for (String key : EXTRA_LISTS) {
            result = strip(result, key, false, disabled);
        }
        if (result.has("secondary_output") && isDisabled(result.get("secondary_output"), disabled)
            && (result.has("main_output") || result.has("output"))) {
            result = result == recipe ? result.deepCopy() : result;
            result.remove("secondary_output");
            result.remove("secondary_chance");
        }
        return result;
    }

    private static JsonObject strip(JsonObject recipe, String key, boolean main, Predicate<String> disabled) {
        if (!(recipe.get(key) instanceof JsonArray list)) {
            return recipe;
        }
        int from = main && !list.isEmpty() && !isByChance(list.get(0)) ? 1 : 0;
        JsonArray kept = new JsonArray();
        for (int i = 0; i < list.size(); i++) {
            if (i < from || !isDisabled(list.get(i), disabled)) {
                kept.add(list.get(i));
            }
        }
        if (kept.size() == list.size() || main && kept.isEmpty()) {
            return recipe;
        }
        JsonObject copy = recipe.deepCopy();
        copy.add(key, kept);
        return copy;
    }

    private static boolean isByChance(JsonElement output) {
        return output.isJsonObject() && output.getAsJsonObject().get("chance") instanceof JsonPrimitive chance
            && chance.isNumber() && chance.getAsFloat() < 1;
    }

    private static boolean isDisabled(JsonElement output, Predicate<String> disabled) {
        String id = idOf(output, 0);
        return id != null && disabled.test(id);
    }

    @Nullable
    private static String idOf(@Nullable JsonElement output, int depth) {
        if (output == null || depth > 3) {
            return null;
        }
        if (output.isJsonPrimitive() && output.getAsJsonPrimitive().isString()) {
            return output.getAsString();
        }
        if (output.isJsonObject()) {
            for (String key : STACK_KEYS) {
                String id = idOf(output.getAsJsonObject().get(key), depth + 1);
                if (id != null) {
                    return id;
                }
            }
        }
        return null;
    }
}
