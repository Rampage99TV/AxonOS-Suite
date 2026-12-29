package it.axonos.recipes.schema;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.jetbrains.annotations.Nullable;

 
public final class SlotModel {

    public static final String FLUID_PREFIX = "~";
    public static final String TAG_PREFIX = "#";
    public static final String UNKNOWN = "?";
    public static final int DEFAULT_FLUID_AMOUNT = 1000;
    public static final int MAX_COUNT = 999;

    private final JsonObject root;
    private final SlotSpec spec;

    public SlotModel(JsonObject root, SlotSpec spec) {
        this.root = root;
        this.spec = spec;
    }

    public SlotSpec spec() {
        return spec;
    }

     

    @Nullable
    private JsonArray array(boolean create) {
        JsonElement value = root.get(spec.key);
        if (value != null && value.isJsonArray()) {
            return value.getAsJsonArray();
        }
        if (!create) {
            return null;
        }
        JsonArray array = new JsonArray();
        root.add(spec.key, array);
        return array;
    }

    @Nullable
    private JsonElement element(int index) {
        if (spec.list) {
            JsonArray array = array(false);
            return array != null && index < array.size() ? array.get(index) : null;
        }
        return index == 0 ? root.get(spec.key) : null;
    }

    private void putElement(int index, JsonElement value) {
        if (!spec.list) {
            root.add(spec.key, value);
            return;
        }
        JsonArray array = array(true);
        if (index < array.size()) {
            array.set(index, value);
        } else if (array.size() < spec.max) {
            array.add(value);
        }
    }

     
    public int size() {
        if (!spec.list) {
            return 1;
        }
        JsonArray array = array(false);
        return array == null ? 0 : array.size();
    }

     
    public boolean canAdd() {
        return spec.list && size() < spec.max;
    }

     
    public void remove(int index) {
        if (!spec.list) {
            root.remove(spec.key);
            return;
        }
        JsonArray array = array(false);
        if (array != null && index < array.size()) {
            array.remove(index);
        }
    }

     

     
    public String get(int index) {
        JsonElement element = element(index);
        if (element == null || element.isJsonNull()) {
            return "";
        }
        return spec.role == SlotSpec.Role.RESULT ? readResult(element) : readIngredient(element);
    }

    public boolean isFluid(int index) {
        return get(index).startsWith(FLUID_PREFIX);
    }

     
    public int count(int index) {
        JsonObject object = object(element(index));
        if (object == null) {
            return -1;
        }
        if (isFluid(index)) {
            JsonElement amount = object.get("amount");
            if (amount != null && amount.isJsonObject()) {
                amount = amount.getAsJsonObject().get("value");
            }
            return amount != null && amount.isJsonPrimitive() ? amount.getAsInt() : DEFAULT_FLUID_AMOUNT;
        }
        JsonObject stack = stackObject(object);
        if (spec.countKey == null) {
            return -1;
        }
        JsonElement count = stack.get(spec.countKey);
        return count != null && count.isJsonPrimitive() ? count.getAsInt() : 1;
    }

     
    public float chance(int index) {
        JsonObject object = object(element(index));
        if (!spec.chance || object == null) {
            return 1F;
        }
        JsonElement chance = object.get("chance");
        return chance != null && chance.isJsonPrimitive() ? chance.getAsFloat() : 1F;
    }

    private static String readIngredient(JsonElement element) {
        if (element.isJsonArray()) {
             
            JsonArray array = element.getAsJsonArray();
            return array.isEmpty() ? "" : readIngredient(array.get(0));
        }
        if (element.isJsonPrimitive()) {
            return element.getAsString();
        }
        JsonObject object = element.getAsJsonObject();
        if (object.has("fluid")) {
            JsonElement fluid = object.get("fluid");
            if (fluid.isJsonObject() && fluid.getAsJsonObject().has("fluid")) {
                fluid = fluid.getAsJsonObject().get("fluid");
            }
            return fluid.isJsonPrimitive() ? FLUID_PREFIX + fluid.getAsString() : UNKNOWN;
        }
        if (object.has("tag") && object.has("amount")) {
            return FLUID_PREFIX + TAG_PREFIX + object.get("tag").getAsString();
        }
        if (object.has("item")) {
            JsonElement item = object.get("item");
            return item.isJsonPrimitive() ? item.getAsString() : readIngredient(item);
        }
        if (object.has("tag")) {
            return TAG_PREFIX + object.get("tag").getAsString();
        }
        for (String nested : new String[]{"ingredient", "ingredients", "base", "children"}) {
            if (object.has(nested)) {
                return readIngredient(object.get(nested));
            }
        }
        if (object.has("id") && object.get("id").isJsonPrimitive()) {
            return object.get("id").getAsString();
        }
        return UNKNOWN;
    }

    private String readResult(JsonElement element) {
        JsonObject object = object(element);
        if (object == null) {
            return element.isJsonPrimitive() ? element.getAsString() : UNKNOWN;
        }
        JsonObject stack = stackObject(object);
        JsonElement id = stack.has("id") ? stack.get("id") : stack.get("item");
        if (id == null || !id.isJsonPrimitive()) {
            return UNKNOWN;
        }
        boolean fluid = spec.fluids && stack.has("amount") && !stack.has("count");
        return (fluid ? FLUID_PREFIX : "") + id.getAsString();
    }

    @Nullable
    private static JsonObject object(@Nullable JsonElement element) {
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
    }

     
    private JsonObject stackObject(JsonObject object) {
        if (spec.role == SlotSpec.Role.RESULT && spec.resultStyle == SlotSpec.ResultStyle.NESTED) {
            JsonElement item = object.get("item");
            if (item != null && item.isJsonObject()) {
                return item.getAsJsonObject();
            }
        }
        return object;
    }

     

     
    public void set(int index, String value) {
        if (value.isEmpty() || value.equals(UNKNOWN)) {
            return;
        }
        boolean existing = index < size() && !get(index).isEmpty();
        int count = existing ? count(index) : -1;
        float chance = existing ? chance(index) : 1F;
        boolean fluid = value.startsWith(FLUID_PREFIX);
        if (fluid && (!existing || !isFluid(index))) {
            count = DEFAULT_FLUID_AMOUNT;
        } else if (!fluid && existing && isFluid(index)) {
            count = 1;
        }
        putElement(index, spec.role == SlotSpec.Role.RESULT ? resultJson(value, count, chance, element(index))
            : ingredientJson(value, count));
    }

     
    public void addCount(int index, int delta) {
        String value = get(index);
        if (value.isEmpty() || value.equals(UNKNOWN)) {
            return;
        }
        int current = count(index);
        if (current < 0) {
            return;
        }
        int max = isFluid(index) ? 1_000_000 : MAX_COUNT;
        int next = Math.max(1, Math.min(max, current + delta));
        putElement(index, spec.role == SlotSpec.Role.RESULT ? resultJson(value, next, chance(index), element(index))
            : ingredientJson(value, next));
    }

     
    public void addChance(int index, float delta) {
        if (!spec.chance || index >= size() || get(index).isEmpty()) {
            return;
        }
        float next = Math.round(Math.max(0.01F, Math.min(1F, chance(index) + delta)) * 100F) / 100F;
        JsonObject object = object(element(index));
        if (object == null) {
            return;
        }
        if (next >= 1F) {
            object.remove("chance");
        } else {
            object.addProperty("chance", next);
        }
    }

    private JsonElement ingredientJson(String value, int count) {
        JsonObject json = new JsonObject();
        if (value.startsWith(FLUID_PREFIX)) {
            String fluid = value.substring(FLUID_PREFIX.length());
            boolean tag = fluid.startsWith(TAG_PREFIX);
            json.addProperty("type", tag ? "neoforge:tag" : "neoforge:single");
            json.addProperty("amount", count > 0 ? count : DEFAULT_FLUID_AMOUNT);
            json.addProperty(tag ? "tag" : "fluid", tag ? fluid.substring(TAG_PREFIX.length()) : fluid);
            return json;
        }
        if (spec.countKey == null) {
            return new JsonPrimitive(value);
        }
        if (value.startsWith(TAG_PREFIX)) {
            json.addProperty("tag", value.substring(TAG_PREFIX.length()));
        } else {
            json.addProperty("item", value);
        }
        if (spec.countAlways || count > 1) {
            json.addProperty(spec.countKey, Math.max(1, count));
        }
        return json;
    }

    private JsonObject resultJson(String value, int count, float chance, @Nullable JsonElement old) {
        JsonObject json = new JsonObject();
        if (value.startsWith(FLUID_PREFIX)) {
            json.addProperty("id", value.substring(FLUID_PREFIX.length()));
            json.addProperty("amount", count > 0 ? count : DEFAULT_FLUID_AMOUNT);
        } else {
            JsonObject stack = new JsonObject();
             
            JsonObject oldObject = object(old);
            JsonObject oldStack = oldObject == null ? null : stackObject(oldObject);
            String idKey = oldStack != null && oldStack.has("item") && oldStack.get("item").isJsonPrimitive() ? "item" : "id";
            stack.add(idKey, new JsonPrimitive(value));
            int c = Math.max(1, count);
            if (spec.countKey != null && (spec.countAlways || c > 1 || spec.resultStyle == SlotSpec.ResultStyle.NESTED)) {
                stack.addProperty(spec.countKey, c);
            }
            if (spec.resultStyle == SlotSpec.ResultStyle.NESTED) {
                json.add("item", stack);
            } else {
                json = stack;
            }
        }
        if (spec.chance && chance < 1F) {
            json.addProperty("chance", chance);
        }
        return json;
    }
}
