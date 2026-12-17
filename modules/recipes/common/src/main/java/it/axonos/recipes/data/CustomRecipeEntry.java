package it.axonos.recipes.data;

import it.axonos.core.util.AxonRegistryHelper;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

 
public final class CustomRecipeEntry {

     
    public static final String TAG_PREFIX = "#";
    public static final int MAX_COUNT = 64;

    private String id;
    private RecipeKind kind;
    private String group = "";
    private String[] ingredients;
    private String result = "";
    private int count = 1;
    private float experience = 0.1F;
    private int cookingTime;
     
    private JsonObject raw = new JsonObject();

    public CustomRecipeEntry(String id, RecipeKind kind) {
        this.id = id;
        this.kind = kind;
        this.ingredients = emptySlots(kind.slots());
        this.cookingTime = kind.defaultCookingTime();
    }

    private static String[] emptySlots(int size) {
        String[] slots = new String[size];
        Arrays.fill(slots, "");
        return slots;
    }

     
    public CustomRecipeEntry copy() {
        CustomRecipeEntry copy = new CustomRecipeEntry(id, kind);
        copy.group = group;
        copy.ingredients = ingredients.clone();
        copy.result = result;
        copy.count = count;
        copy.experience = experience;
        copy.cookingTime = cookingTime;
        copy.raw = raw.deepCopy();
        return copy;
    }

     

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id == null ? "" : id.trim();
    }

    @Nullable
    public Identifier parsedId() {
        return id.contains(":") ? AxonRegistryHelper.parseId(id) : null;
    }

    public RecipeKind getKind() {
        return kind;
    }

     
    public void setKind(RecipeKind newKind) {
        if (newKind == kind) {
            return;
        }
        if (newKind.slots() != ingredients.length) {
            String first = Arrays.stream(ingredients).filter(s -> !s.isEmpty()).findFirst().orElse("");
            ingredients = emptySlots(newKind.slots());
            ingredients[newKind.slots() == 9 ? 4 : 0] = first;
        }
        if (newKind.isCooking() && (kind.isCrafting() || cookingTime == kind.defaultCookingTime())) {
            cookingTime = newKind.defaultCookingTime();
        }
        kind = newKind;
    }

     
    public static CustomRecipeEntry modded(String id, JsonObject recipeJson) {
        CustomRecipeEntry entry = new CustomRecipeEntry(id, RecipeKind.MODDED);
        entry.raw = recipeJson.deepCopy();
        return entry;
    }

     
    public JsonObject getRaw() {
        return raw;
    }

    public void setRaw(JsonObject raw) {
        this.raw = raw;
    }

     
    public String rawType() {
        JsonElement type = raw.get("type");
        return type != null && type.isJsonPrimitive() ? type.getAsString() : "";
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group == null ? "" : group.trim();
    }

    public int slotCount() {
        return ingredients.length;
    }

    public String getIngredient(int slot) {
        return ingredients[slot];
    }

    public void setIngredient(int slot, @Nullable String value) {
        ingredients[slot] = value == null ? "" : value.trim();
    }

    public List<String> getIngredients() {
        return List.of(ingredients);
    }

     
    public void clearIngredients() {
        Arrays.fill(ingredients, "");
    }

    public String getResult() {
        return result;
    }

    public void setResult(@Nullable String result) {
        this.result = result == null ? "" : result.trim();
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = Math.max(1, Math.min(MAX_COUNT, count));
    }

    public float getExperience() {
        return experience;
    }

    public void setExperience(float experience) {
        this.experience = Math.max(0F, experience);
    }

    public int getCookingTime() {
        return cookingTime;
    }

    public void setCookingTime(int cookingTime) {
        this.cookingTime = Math.max(1, cookingTime);
    }

    public static boolean isTag(String ingredient) {
        return ingredient.startsWith(TAG_PREFIX);
    }

     
    @Nullable
    public static Identifier tagId(String ingredient) {
        return isTag(ingredient) ? AxonRegistryHelper.parseId(ingredient.substring(1)) : null;
    }

     
    public String fileName() {
        Identifier rl = parsedId();
        String base = rl == null ? id.replaceAll("[^a-z0-9_.-]", "_") : rl.getNamespace() + "_" + rl.getPath().replace('/', '_');
        return base + ".json";
    }

     

     
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        if (parsedId() == null) {
            errors.add("Invalid recipe ID (use namespace:path)");
        }
        if (kind.isModded()) {
            if (rawType().isEmpty() || AxonRegistryHelper.parseId(rawType()) == null) {
                errors.add("Missing or invalid recipe \"type\"");
            }
            return errors;
        }
        if (result.isEmpty()) {
            errors.add("Missing output item");
        } else if (!result.contains(":") || AxonRegistryHelper.parseId(result) == null) {
            errors.add("Invalid output item ID: " + result);
        }
        boolean any = false;
        for (String ingredient : ingredients) {
            if (ingredient.isEmpty()) {
                continue;
            }
            any = true;
            boolean valid = isTag(ingredient) ? tagId(ingredient) != null : AxonRegistryHelper.parseId(ingredient) != null;
            if (!valid) {
                errors.add("Invalid ingredient: " + ingredient);
            }
        }
        if (!any) {
            errors.add(kind.isCrafting() ? "Grid is empty" : "Missing input ingredient");
        }
        return errors;
    }

     

    private static JsonObject ingredientJson(String ingredient) {
        JsonObject json = new JsonObject();
        if (isTag(ingredient)) {
            json.addProperty("tag", ingredient.substring(1));
        } else {
            json.addProperty("item", ingredient);
        }
        return json;
    }

     
    public JsonObject toRecipeJson() {
        if (kind.isModded()) {
            return raw.deepCopy();
        }
        JsonObject json = new JsonObject();
        json.addProperty("type", kind.vanillaType());
        if (!group.isEmpty()) {
            json.addProperty("group", group);
        }
        json.addProperty("category", "misc");

        JsonObject resultJson = new JsonObject();
        resultJson.addProperty("id", result);

        switch (kind) {
            case SHAPED -> {
                 
                int minRow = 3, maxRow = -1, minCol = 3, maxCol = -1;
                for (int i = 0; i < 9; i++) {
                    if (!ingredients[i].isEmpty()) {
                        minRow = Math.min(minRow, i / 3);
                        maxRow = Math.max(maxRow, i / 3);
                        minCol = Math.min(minCol, i % 3);
                        maxCol = Math.max(maxCol, i % 3);
                    }
                }
                Map<String, Character> symbols = new LinkedHashMap<>();
                JsonArray pattern = new JsonArray();
                for (int row = minRow; row <= maxRow; row++) {
                    StringBuilder line = new StringBuilder();
                    for (int col = minCol; col <= maxCol; col++) {
                        String ingredient = ingredients[row * 3 + col];
                        if (ingredient.isEmpty()) {
                            line.append(' ');
                        } else {
                            line.append(symbols.computeIfAbsent(ingredient, k -> (char) ('A' + symbols.size())));
                        }
                    }
                    pattern.add(line.toString());
                }
                JsonObject key = new JsonObject();
                symbols.forEach((ingredient, symbol) -> key.add(String.valueOf(symbol), ingredientJson(ingredient)));
                json.add("pattern", pattern);
                json.add("key", key);
                resultJson.addProperty("count", count);
            }
            case SHAPELESS -> {
                JsonArray list = new JsonArray();
                for (String ingredient : ingredients) {
                    if (!ingredient.isEmpty()) {
                        list.add(ingredientJson(ingredient));
                    }
                }
                json.add("ingredients", list);
                resultJson.addProperty("count", count);
            }
            default -> {
                json.add("ingredient", ingredientJson(ingredients[0]));
                json.addProperty("experience", experience);
                json.addProperty("cookingtime", cookingTime);
            }
        }
        json.add("result", resultJson);
        return json;
    }

     

     
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("id", id);
        json.addProperty("type", kind.serialName());
        if (kind.isModded()) {
            json.add("recipe", raw.deepCopy());
            return json;
        }
        json.addProperty("group", group);
        switch (kind) {
            case SHAPED -> {
                JsonArray grid = new JsonArray();
                for (int row = 0; row < 3; row++) {
                    JsonArray line = new JsonArray();
                    for (int col = 0; col < 3; col++) {
                        line.add(ingredients[row * 3 + col]);
                    }
                    grid.add(line);
                }
                json.add("grid", grid);
            }
            case SHAPELESS -> {
                JsonArray list = new JsonArray();
                for (String ingredient : ingredients) {
                    if (!ingredient.isEmpty()) {
                        list.add(ingredient);
                    }
                }
                json.add("ingredients", list);
            }
            default -> json.addProperty("ingredient", ingredients[0]);
        }
        json.addProperty("result", result);
        if (kind.isCrafting()) {
            json.addProperty("count", count);
        } else {
            json.addProperty("experience", experience);
            json.addProperty("cookingTime", cookingTime);
        }
        return json;
    }

     
    public static CustomRecipeEntry fromJson(JsonElement element) {
        if (!element.isJsonObject()) {
            throw new JsonParseException("Expected a JSON object");
        }
        JsonObject json = element.getAsJsonObject();
        RecipeKind kind = RecipeKind.bySerialName(string(json, "type", ""));
        if (kind == null) {
            throw new JsonParseException("Unknown or missing recipe type: " + json.get("type"));
        }
        if (kind.isModded()) {
            JsonElement recipe = json.get("recipe");
            if (recipe == null || !recipe.isJsonObject()) {
                throw new JsonParseException("Missing object 'recipe'");
            }
            return modded(string(json, "id", ""), recipe.getAsJsonObject());
        }
        CustomRecipeEntry entry = new CustomRecipeEntry(string(json, "id", ""), kind);
        entry.setGroup(string(json, "group", ""));
        entry.setResult(string(json, "result", ""));
        switch (kind) {
            case SHAPED -> {
                JsonArray grid = array(json, "grid");
                for (int row = 0; row < Math.min(3, grid.size()); row++) {
                    JsonArray line = grid.get(row).getAsJsonArray();
                    for (int col = 0; col < Math.min(3, line.size()); col++) {
                        entry.setIngredient(row * 3 + col, line.get(col).getAsString());
                    }
                }
            }
            case SHAPELESS -> {
                JsonArray list = array(json, "ingredients");
                if (list.size() > 9) {
                    throw new JsonParseException("Shapeless recipes take at most 9 ingredients");
                }
                for (int i = 0; i < list.size(); i++) {
                    entry.setIngredient(i, list.get(i).getAsString());
                }
            }
            default -> entry.setIngredient(0, string(json, "ingredient", ""));
        }
        if (json.has("count")) {
            entry.setCount(json.get("count").getAsInt());
        }
        if (json.has("experience")) {
            entry.setExperience(json.get("experience").getAsFloat());
        }
        if (json.has("cookingTime")) {
            entry.setCookingTime(json.get("cookingTime").getAsInt());
        }
        return entry;
    }

    private static String string(JsonObject json, String key, String fallback) {
        JsonElement value = json.get(key);
        return value == null || value.isJsonNull() ? fallback : value.getAsString();
    }

    private static JsonArray array(JsonObject json, String key) {
        JsonElement value = json.get(key);
        if (value == null || !value.isJsonArray()) {
            throw new JsonParseException("Missing array '" + key + "'");
        }
        return value.getAsJsonArray();
    }
}
