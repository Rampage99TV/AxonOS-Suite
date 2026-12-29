package it.axonos.check.analysis;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


class EditScannerTest {

    private static final Set<String> KNOWN = Set.of("minecraft", "test", "minecraft:stone", "minecraft:book", "minecraft:crafting_shaped",
        "test:recipe", "test:table", "minecraft:logs", "minecraft:overworld", "test:gears", "test:gear");

    private final EditScanner scanner = new EditScanner((PackContent) Proxy.newProxyInstance(EditScannerTest.class.getClassLoader(),
        new Class<?>[]{PackContent.class}, (proxy, method, args) -> KNOWN.contains((String) args[0])));

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    private Finding only() {
        assertEquals(1, scanner.findings().size(), scanner.findings().toString());
        return scanner.findings().get(0);
    }

    @Test
    void customRecipeWithRemovedMod() {
        scanner.customRecipe(json("{\"id\":\"test:recipe\",\"type\":\"crafting_shapeless\",\"ingredients\":[\"minecraft:stone\",\"gone:dust\"],\"result\":\"minecraft:stone\"}"), false);
        assertEquals(Finding.Reason.MISSING_MOD, only().reason());
        assertEquals(List.of("gone:dust"), only().details());
        assertEquals("test:recipe", only().target());
    }

    @Test
    void moddedRecipeListsEveryMissingPart() {
        scanner.customRecipe(json("{\"id\":\"test:recipe\",\"type\":\"modded\",\"recipe\":{\"type\":\"gone:press\",\"input\":{\"tag\":\"minecraft:logs\"},\"output\":{\"id\":\"test:lost\"}}}"), false);
        assertEquals(List.of("gone:press", "test:lost"), only().details());
    }

    @Test
    void healthyEditsAreNotReported() {
        scanner.customRecipe(json("{\"id\":\"test:recipe\",\"type\":\"smelting\",\"ingredient\":\"#minecraft:logs\",\"result\":\"minecraft:stone\"}"), false);
        scanner.disabledRecipes(JsonParser.parseString("[\"test:recipe\"]"));
        scanner.lootEdit(json("{\"targetTable\":\"test:table\",\"removeItems\":[\"stone\"],\"addPools\":[{\"entries\":[{\"type\":\"tag\",\"id\":\"minecraft:logs\"}]}]}"));
        scanner.stage("a", json("{\"icon\":\"minecraft:book\",\"locks\":{\"recipes\":[\"test:recipe/generated/x\",\"!output:minecraft:stone\",\"@test\"],\"dimensions\":[\"minecraft:overworld\"]}}"), Set.of("a"));
        scanner.unify(json("{\"choices\":{\"test:gears\":\"test:gear\"}}"));
        assertTrue(scanner.findings().isEmpty(), scanner.findings().toString());
    }

    @Test
    void stageWithRemovedModAndStage() {
        scanner.stage("a", json("{\"name\":\"Iron age\",\"requires\":[\"stone_age\"],\"locks\":{\"items\":[\"@gone\"]}}"), Set.of("a"));
        assertEquals(List.of("@gone", "stone_age"), only().details());
        assertEquals("Iron age", only().subject());
        assertEquals("a", only().target());
    }

    @Test
    void disabledItemsAndLoot() {
        scanner.disabledItems(json("{\"disabled\":[\"!gone:item\",\"minecraft:stone\"]}"));
        scanner.disabledLoot(JsonParser.parseString("[\"test:lost\"]"));
        assertEquals(List.of(Finding.Reason.MISSING_MOD, Finding.Reason.MISSING_CONTENT),
            scanner.findings().stream().map(Finding::reason).toList());
    }
}
