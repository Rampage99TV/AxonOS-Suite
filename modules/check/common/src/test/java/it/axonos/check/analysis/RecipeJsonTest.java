package it.axonos.check.analysis;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


class RecipeJsonTest {

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    @Test
    void readsOutputsOfModdedRecipes() {
        assertEquals(Set.of("create:wheat_flour", "minecraft:wheat_seeds"), RecipeJson.outputs(json("""
            {"type":"create:milling","ingredients":[{"item":"minecraft:wheat"}],
             "results":[{"id":"create:wheat_flour"},{"id":"minecraft:wheat_seeds","chance":0.25}]}""")).items());
        assertEquals(Set.of("mekanism:dust_iron"), RecipeJson.outputs(json("""
            {"type":"mekanism:crushing","input":{"count":1,"item":"minecraft:iron_ingot"},"output":{"count":1,"id":"mekanism:dust_iron"}}""")).items());
        assertEquals(Set.of("c:ingots/steel"), RecipeJson.outputs(json("""
            {"type":"immersiveengineering:blast_furnace","input":{"tag":"c:ingots/iron"},"result":{"tag":"c:ingots/steel"}}""")).tags());
    }

    @Test
    void ingredientOrderAndTimeDoNotMatter() {
        JsonObject a = json("{\"type\":\"m:mix\",\"ingredients\":[{\"item\":\"a:a\"},{\"item\":\"a:b\"}],\"time\":10,\"result\":{\"id\":\"a:c\"}}");
        JsonObject b = json("{\"type\":\"m:mix\",\"ingredients\":[{\"item\":\"a:b\"},{\"item\":\"a:a\"}],\"time\":90,\"result\":{\"id\":\"a:d\"}}");
        assertEquals(RecipeJson.inputKey(a), RecipeJson.inputKey(b));
        assertNotEquals(RecipeJson.outputKey(a), RecipeJson.outputKey(b));
    }

    @Test
    void patternRowsKeepTheirOrder() {
        assertNotEquals(RecipeJson.inputKey(json("{\"pattern\":[\"A\",\"B\"]}")), RecipeJson.inputKey(json("{\"pattern\":[\"B\",\"A\"]}")));
    }

    @Test
    void recognizesSpecialIngredients() {
        assertTrue(RecipeJson.hasSpecialIngredients(json("{\"ingredients\":[{\"type\":\"neoforge:components\",\"items\":\"a:b\"}]}")));
        assertFalse(RecipeJson.hasSpecialIngredients(json("{\"ingredients\":[{\"item\":\"a:b\"},[{\"tag\":\"a:c\"},{\"item\":\"a:d\"}]]}")));
    }
}
