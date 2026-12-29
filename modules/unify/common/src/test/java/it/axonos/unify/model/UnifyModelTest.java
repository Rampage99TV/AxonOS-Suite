package it.axonos.unify.model;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;


class UnifyModelTest {

    private static final List<MaterialGroup> GROUPS = MaterialGroups.find(Map.of(
        "c:ingots/copper", List.of("b:copper", "minecraft:copper_ingot", "a:copper"),
        "c:raw_materials/copper", List.of("minecraft:raw_copper", "a:raw_copper"),
        "c:ingots/tin", List.of("a:tin", "b:tin"),
        "c:ingots/lead", List.of("a:lead"),
        "c:ingots", List.of("a:tin", "a:lead"),
        "c:gems/certus", List.of("ae2:certus", "ae2:charged_certus"),
        "c:rods/wooden", List.of("minecraft:stick", "ie:treated_stick"),
        "c:ores/tin", List.of("a:tin_ore", "b:tin_ore"),
        "minecraft:logs/oak", List.of("a:x", "b:x")));

    private static final Unification UNIFICATION = new Unification(GROUPS, Map.of(
        "c:ingots/copper", "minecraft:copper_ingot", "c:raw_materials/copper", "minecraft:raw_copper", "c:ingots/tin", "gone:tin"));

    private static JsonObject json(String text) {
        return JsonParser.parseString(text.replace('\'', '"')).getAsJsonObject();
    }

    private static JsonObject rewrite(String text, boolean strings) {
        return RecipeRewriter.rewrite(json(text), UNIFICATION, RecipeRewriter.Mode.INGREDIENTS_TO_TAGS, strings).json();
    }

    @Test
    void onlyMaterialTagsWithDuplicatesBecomeGroups() {
        assertEquals(List.of("c:ingots/copper", "c:raw_materials/copper", "c:ingots/tin"), GROUPS.stream().map(MaterialGroup::tag).toList());
        assertEquals(List.of("minecraft:copper_ingot", "a:copper", "b:copper"), GROUPS.getFirst().items());
        assertEquals("Raw materials", GROUPS.get(1).formName());
    }

    @Test
    void suggestionPrefersVanillaThenTheModWithMostMaterials() {
        Map<String, Integer> counts = MaterialGroups.countByMod(GROUPS);
        assertEquals("minecraft:copper_ingot", MaterialGroups.suggest(GROUPS.getFirst(), counts));
        assertEquals("a:tin", MaterialGroups.suggest(GROUPS.get(2), counts));
    }

    @Test
    void groupsWithTwoItemsOfTheSameModAreNotClearCut() {
        assertTrue(MaterialGroups.isClearCut(GROUPS.getFirst()));
        assertFalse(MaterialGroups.isClearCut(new MaterialGroup("c:gems/certus", List.of("ae2:certus", "ae2:charged_certus", "x:certus"))));
    }

    @Test
    void choicesOfMissingItemsAreIgnored() {
        assertNull(UNIFICATION.chosenOf("c:ingots/tin"));
        assertEquals("a:tin", UNIFICATION.replace("a:tin"));
        assertEquals("minecraft:copper_ingot", UNIFICATION.replace("b:copper"));
    }

    @Test
    void ingredientsBecomeTagsAndResultsTheChosenItem() {
        assertEquals(json("{'type':'create:mixing','ingredients':[{'tag':'c:ingots/copper'},{'item':'x:y'}],'results':[{'count':2,'id':'minecraft:copper_ingot'}]}"),
            rewrite("{'type':'create:mixing','ingredients':[{'item':'a:copper'},{'item':'x:y'}],'results':[{'count':2,'id':'a:copper'}]}", false));
        assertEquals(json("{'type':'ie:alloy','input0':{'tag':'c:ingots/copper','count':3},'result':{'item':'minecraft:copper_ingot'}}"),
            rewrite("{'type':'ie:alloy','input0':{'item':'minecraft:copper_ingot','count':3},'result':{'tag':'c:ingots/copper'}}", false));
        assertEquals(json("{'type':'x','result':'minecraft:copper_ingot'}"), rewrite("{'type':'x','result':'b:copper'}", false));
    }

    @Test
    void customIngredientsAndConditionsKeepTheirShape() {
        assertEquals(json("{'type':'x','ingredient':{'type':'neoforge:components','items':'minecraft:copper_ingot'}}"),
            rewrite("{'type':'x','ingredient':{'type':'neoforge:components','items':'a:copper'}}", false));
        String conditional = "{'type':'x','neoforge:conditions':[{'type':'neoforge:item_exists','item':'a:copper'}],'fluid':'a:copper'}";
        assertEquals(json(conditional), rewrite(conditional, false));
    }

    @Test
    void stringIngredients() {
        assertEquals(json("{'type':'minecraft:crafting_shapeless','ingredients':['#c:ingots/copper','#c:ingots/copper',['minecraft:copper_ingot','x:y']],'result':{'id':'x:z'}}"),
            rewrite("{'type':'minecraft:crafting_shapeless','ingredients':['a:copper','b:copper',['a:copper','b:copper','x:y']],'result':{'id':'x:z'}}", true));
        assertEquals(json("{'type':'minecraft:smelting','ingredient':'#c:raw_materials/copper','result':{'id':'minecraft:copper_ingot'}}"),
            rewrite("{'type':'minecraft:smelting','ingredient':['a:raw_copper','minecraft:raw_copper'],'result':{'id':'b:copper'}}", true));
    }

    @Test
    void untouchedRecipesAreReported() {
        assertFalse(RecipeRewriter.rewrite(json("{'type':'x','result':'x:y'}"), UNIFICATION, RecipeRewriter.Mode.INGREDIENTS_TO_TAGS, false).touched());
        assertTrue(RecipeRewriter.rewrite(json("{'type':'x','input':{'tag':'c:ingots/copper'}}"), UNIFICATION,
            RecipeRewriter.Mode.INGREDIENTS_TO_TAGS, false).touched());
    }

    @Test
    void signaturesIgnoreWhatDoesNotMatter() {
        String a = RecipeSignature.of(json("{'type':'minecraft:smelting','category':'misc','ingredient':{'tag':'t'},'result':{'id':'x','count':1},'experience':0.7,'cookingtime':200}"));
        String b = RecipeSignature.of(json("{'type':'minecraft:smelting','ingredient':{'tag':'t'},'result':{'id':'x'},'cookingtime':100}"));
        assertEquals(a, b);
        String shaped = RecipeSignature.of(json("{'type':'minecraft:crafting_shaped','key':{'#':{'tag':'t'}},'pattern':['###','###','###'],'result':{'id':'x'}}"));
        String nine = "{'tag':'t'},".repeat(8) + "{'tag':'t'}";
        assertEquals(shaped, RecipeSignature.of(json("{'type':'minecraft:crafting_shapeless','ingredients':[" + nine + "],'result':{'id':'x','count':1}}")));
        assertNotEquals(shaped, RecipeSignature.of(json("{'type':'minecraft:crafting_shapeless','ingredients':[" + nine + "],'result':{'id':'x','count':2}}")));
    }

    @Test
    void conversionsBetweenTheSameMaterialAreNoops() {
        assertTrue(RecipeSignature.isNoop(rewrite(
            "{'type':'minecraft:crafting_shapeless','ingredients':[{'item':'a:copper'}],'result':{'id':'b:copper'}}", false), UNIFICATION));
        assertFalse(RecipeSignature.isNoop(rewrite(
            "{'type':'minecraft:crafting_shapeless','ingredients':[{'item':'a:raw_copper'}],'result':{'id':'b:copper'}}", false), UNIFICATION));
        assertFalse(RecipeSignature.isNoop(rewrite(
            "{'type':'minecraft:crafting_shapeless','ingredients':[{'item':'a:copper'}],'result':{'id':'b:copper','count':2}}", false), UNIFICATION));
    }

    @Test
    void settingsRoundTrip() {
        UnifySettings settings = new UnifySettings();
        settings.choices.put("c:ingots/tin", "a:tin");
        settings.convertInventories = true;
        assertTrue(settings.sameAs(UnifySettings.fromJson(settings.toJson())));
    }
}
