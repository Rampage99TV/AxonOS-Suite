package it.axonos.recipes.data;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.axonos.recipes.schema.SlotModel;
import it.axonos.recipes.schema.SlotSpec;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;


class IngredientFormatTest {

    private static JsonObject recipe(String json) {
        return CustomRecipeEntry.fromJson(JsonParser.parseString(json)).toRecipeJson();
    }

    @Test
    void shapedKeysAreStrings() {
        JsonObject json = recipe("""
            {"id":"a:b","type":"crafting_shaped","grid":[["#minecraft:planks","",""],["minecraft:dirt","",""],["","",""]],"result":"minecraft:stick","count":4}""");
        assertEquals("{\"A\":\"#minecraft:planks\",\"B\":\"minecraft:dirt\"}", json.get("key").toString());
    }

    @Test
    void shapelessIngredientsAreStrings() {
        JsonObject json = recipe("""
            {"id":"a:b","type":"crafting_shapeless","ingredients":["minecraft:dirt","#minecraft:planks"],"result":"minecraft:stick","count":1}""");
        assertEquals("[\"minecraft:dirt\",\"#minecraft:planks\"]", json.get("ingredients").toString());
    }

    @Test
    void cookingIngredientIsAString() {
        JsonObject json = recipe("""
            {"id":"a:b","type":"smelting","ingredient":"minecraft:dirt","result":"minecraft:stick"}""");
        assertEquals("\"minecraft:dirt\"", json.get("ingredient").toString());
    }

    @Test
    void slotsWithoutCountAreStrings() {
        JsonObject root = new JsonObject();
        SlotModel slot = new SlotModel(root, SlotSpec.ingredient("ingredient", "Input"));
        slot.set(0, "#minecraft:planks");
        assertEquals("{\"ingredient\":\"#minecraft:planks\"}", root.toString());
        assertEquals("#minecraft:planks", slot.get(0));
    }
}
