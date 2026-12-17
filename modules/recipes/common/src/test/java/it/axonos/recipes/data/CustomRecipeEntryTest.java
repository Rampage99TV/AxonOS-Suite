package it.axonos.recipes.data;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CustomRecipeEntryTest {

    private static CustomRecipeEntry shapedPickaxe() {
        CustomRecipeEntry entry = new CustomRecipeEntry("mypack:obsidian_pick", RecipeKind.SHAPED);
        entry.setIngredient(0, "minecraft:obsidian");
        entry.setIngredient(1, "minecraft:obsidian");
        entry.setIngredient(2, "minecraft:obsidian");
        entry.setIngredient(4, "#c:rods/wooden");
        entry.setIngredient(7, "#c:rods/wooden");
        entry.setResult("minecraft:diamond_pickaxe");
        return entry;
    }

    @Test
    void shapedRecipeJsonTrimsTheGridAndSharesKeys() {
        CustomRecipeEntry entry = new CustomRecipeEntry("mypack:two_sticks", RecipeKind.SHAPED);
        entry.setIngredient(4, "minecraft:stick");
        entry.setIngredient(7, "minecraft:stick");
        entry.setResult("minecraft:torch");
        entry.setCount(4);

        JsonObject json = entry.toRecipeJson();

        assertEquals("minecraft:crafting_shaped", json.get("type").getAsString());
        assertEquals("[\"A\",\"A\"]", json.get("pattern").toString(), "trimmed to the middle column");
        assertEquals("minecraft:stick", json.getAsJsonObject("key").getAsJsonObject("A").get("item").getAsString());
        assertEquals(4, json.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("minecraft:torch", json.getAsJsonObject("result").get("id").getAsString());
    }

    @Test
    void tagsBecomeTagIngredients() {
        JsonObject json = shapedPickaxe().toRecipeJson();

        assertEquals("[\"AAA\",\" B \",\" B \"]", json.get("pattern").toString());
        assertEquals("c:rods/wooden", json.getAsJsonObject("key").getAsJsonObject("B").get("tag").getAsString());
    }

    @Test
    void cookingRecipeJsonHasTimeAndExperience() {
        CustomRecipeEntry entry = new CustomRecipeEntry("mypack:glass", RecipeKind.BLASTING);
        entry.setIngredient(0, "#minecraft:sand");
        entry.setResult("minecraft:glass");
        entry.setExperience(0.5F);

        JsonObject json = entry.toRecipeJson();

        assertEquals("minecraft:blasting", json.get("type").getAsString());
        assertEquals(100, json.get("cookingtime").getAsInt(), "vanilla blasting default");
        assertEquals(0.5F, json.get("experience").getAsFloat(), 1e-6F);
        assertEquals("minecraft:sand", json.getAsJsonObject("ingredient").get("tag").getAsString());
    }

    @Test
    void axonFileFormatRoundTrips() {
        CustomRecipeEntry original = shapedPickaxe();
        original.setGroup("picks");
        original.setCount(2);

        CustomRecipeEntry read = CustomRecipeEntry.fromJson(original.toJson());

        assertEquals(original.getId(), read.getId());
        assertEquals(RecipeKind.SHAPED, read.getKind());
        assertEquals(original.getIngredients(), read.getIngredients());
        assertEquals("minecraft:diamond_pickaxe", read.getResult());
        assertEquals("picks", read.getGroup());
        assertEquals(2, read.getCount());
    }

    @Test
    void moddedRecipesKeepTheirJson() {
        JsonObject raw = JsonParser.parseString("{\"type\":\"create:milling\",\"processingTime\":50}").getAsJsonObject();
        CustomRecipeEntry entry = CustomRecipeEntry.modded("mypack:mill", raw);
        raw.addProperty("processingTime", 1);

        CustomRecipeEntry read = CustomRecipeEntry.fromJson(entry.toJson());

        assertEquals(RecipeKind.MODDED, read.getKind());
        assertEquals("create:milling", read.rawType());
        assertEquals(50, read.toRecipeJson().get("processingTime").getAsInt(), "the source object was copied");
        assertTrue(read.validate().isEmpty());
    }

    @Test
    void fromJsonRejectsBadInput() {
        assertThrows(JsonParseException.class, () -> CustomRecipeEntry.fromJson(JsonParser.parseString("[]")));
        assertThrows(JsonParseException.class,
            () -> CustomRecipeEntry.fromJson(JsonParser.parseString("{\"id\":\"a:b\",\"type\":\"nope\"}")));
        assertThrows(JsonParseException.class,
            () -> CustomRecipeEntry.fromJson(JsonParser.parseString("{\"id\":\"a:b\",\"type\":\"crafting_shaped\"}")));
    }

    @Test
    void validateReportsMissingPieces() {
        CustomRecipeEntry entry = new CustomRecipeEntry("no namespace", RecipeKind.SHAPELESS);

        List<String> errors = entry.validate();

        assertTrue(errors.contains("Invalid recipe ID (use namespace:path)"), errors.toString());
        assertTrue(errors.contains("Missing output item"), errors.toString());
        assertTrue(errors.contains("Grid is empty"), errors.toString());
        assertTrue(shapedPickaxe().validate().isEmpty(), shapedPickaxe().validate().toString());
    }

    @Test
    void switchingToCookingKeepsTheFirstIngredient() {
        CustomRecipeEntry entry = shapedPickaxe();

        entry.setKind(RecipeKind.SMELTING);

        assertEquals(1, entry.slotCount());
        assertEquals("minecraft:obsidian", entry.getIngredient(0));
        assertEquals(200, entry.getCookingTime());
    }

    @Test
    void countAndNamesAreClampedAndTrimmed() {
        CustomRecipeEntry entry = new CustomRecipeEntry("a:b", RecipeKind.SHAPELESS);
        entry.setCount(0);
        assertEquals(1, entry.getCount());
        entry.setCount(1000);
        assertEquals(CustomRecipeEntry.MAX_COUNT, entry.getCount());
        assertEquals("mypack_tools_pick.json", new CustomRecipeEntry("mypack:tools/pick", RecipeKind.SHAPED).fileName());
        assertEquals(RecipeKind.SMOKING, RecipeKind.bySerialName("minecraft:smoking"));
        assertNull(RecipeKind.bySerialName(null));
    }
}
