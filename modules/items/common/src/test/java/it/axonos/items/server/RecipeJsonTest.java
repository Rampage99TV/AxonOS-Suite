package it.axonos.items.server;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;


class RecipeJsonTest {

    private static JsonElement strip(String json) {
        return RecipeJson.withoutExtraOutputs(JsonParser.parseString(json), "a:gone"::equals);
    }

    @Test
    void dropsOnlyDisabledExtraOutputs() {
        assertEquals(JsonParser.parseString("{results:[{id:'a:dust'},{id:'a:nugget',chance:0.1}]}"),
            strip("{results:[{id:'a:dust'},{id:'a:gone',chance:0.5},{id:'a:nugget',chance:0.1}]}"));
        assertEquals(JsonParser.parseString("{result:[{item:{id:'a:x'}}]}"), strip("{result:[{item:{id:'a:x'}},{item:{id:'a:gone'}}]}"));
        assertEquals(JsonParser.parseString("{secondaries:[]}"), strip("{secondaries:[{chance:1,output:{id:'a:gone'}}]}"));
        assertEquals(JsonParser.parseString("{main_output:{id:'a:x'}}"),
            strip("{main_output:{id:'a:x'},secondary_output:{id:'a:gone'},secondary_chance:0.5}"));
    }

    @Test
    void leavesTheMainOutputAndOtherRecipesAlone() {
        JsonElement main = JsonParser.parseString("{results:[{id:'a:gone'},{id:'a:x'}]}");
        assertSame(main, RecipeJson.withoutExtraOutputs(main, "a:gone"::equals));
        JsonElement single = JsonParser.parseString("{result:{id:'a:gone'},ingredients:[{item:'a:gone'}]}");
        assertSame(single, RecipeJson.withoutExtraOutputs(single, "a:gone"::equals));
    }

    @Test
    void outputsThatAreAllByChanceHaveNoMainOne() {
        assertEquals(JsonParser.parseString("{results:[{id:'a:nugget',chance:0.1}]}"),
            strip("{results:[{id:'a:gone',chance:0.25},{id:'a:nugget',chance:0.1}]}"));
        JsonElement only = JsonParser.parseString("{results:[{id:'a:gone',chance:0.25}]}");
        assertSame(only, RecipeJson.withoutExtraOutputs(only, "a:gone"::equals));
        JsonElement weights = JsonParser.parseString("{results:[{id:'a:gone',chance:120},{id:'a:x',chance:8}]}");
        assertSame(weights, RecipeJson.withoutExtraOutputs(weights, "a:gone"::equals));
    }
}
