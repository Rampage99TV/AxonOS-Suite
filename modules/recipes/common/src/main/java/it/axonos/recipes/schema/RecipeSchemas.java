package it.axonos.recipes.schema;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static it.axonos.recipes.schema.ParamSpec.boolParam;
import static it.axonos.recipes.schema.ParamSpec.chemical;
import static it.axonos.recipes.schema.ParamSpec.enumParam;
import static it.axonos.recipes.schema.ParamSpec.floatParam;
import static it.axonos.recipes.schema.ParamSpec.intParam;
import static it.axonos.recipes.schema.SlotSpec.ingredient;
import static it.axonos.recipes.schema.SlotSpec.ingredients;
import static it.axonos.recipes.schema.SlotSpec.result;
import static it.axonos.recipes.schema.SlotSpec.results;

 
public final class RecipeSchemas {

    private static final Map<String, RecipeSchema> SCHEMAS = new LinkedHashMap<>();

     
    private static final Map<String, Workstation> WORKSTATIONS = new LinkedHashMap<>();

     
    public record Workstation(String item, @Nullable String note) {
    }

    static {
        station("minecraft:crafting_shaped", "minecraft:crafting_table", null);
        station("minecraft:crafting_shapeless", "minecraft:crafting_table", null);
        station("minecraft:crafting_transmute", "minecraft:crafting_table", null);
        station("minecraft:smelting", "minecraft:furnace", null);
        station("minecraft:blasting", "minecraft:blast_furnace", null);
        station("minecraft:smoking", "minecraft:smoker", null);
        station("minecraft:campfire_cooking", "minecraft:campfire", null);
        station("minecraft:stonecutting", "minecraft:stonecutter", null);
        station("minecraft:smithing_transform", "minecraft:smithing_table", null);
        station("minecraft:smithing_trim", "minecraft:smithing_table", null);
        station("create:mechanical_crafting", "create:mechanical_crafter", "Mechanical Crafters grid");
        station("create:sequenced_assembly", "create:depot", "Sequenced assembly (belt or depot)");
        station("create:splashing", "create:encased_fan", "Encased Fan + Water (bulk washing)");
        station("create:haunting", "create:encased_fan", "Encased Fan + Soul Fire (bulk haunting)");
        station("create:sandpaper_polishing", "create:sand_paper", "Sand Paper (held, right-click)");
        station("create:mixing", "create:mechanical_mixer", "Mechanical Mixer + Basin");
        station("create:compacting", "create:mechanical_press", "Mechanical Press + Basin");
        station("create:item_application", "create:andesite_casing", "Right-click the block with the item");
        station("create:emptying", "create:item_drain", null);
        station("create:filling", "create:spout", null);
        station("create:deploying", "create:deployer", null);
        station("mekanism:metallurgic_infusing", "mekanism:metallurgic_infuser", null);
    }

    private static void station(String type, String item, @Nullable String note) {
        WORKSTATIONS.put(type, new Workstation(item, note));
    }

     
    @Nullable
    public static Workstation workstation(String typeId) {
        Workstation station = WORKSTATIONS.get(typeId);
        if (station != null) {
            return station;
        }
        RecipeSchema schema = SCHEMAS.get(typeId);
        return schema != null ? new Workstation(schema.icon(), null) : null;
    }

    static {
         
        register("minecraft:stonecutting", "Stonecutter", "minecraft:stonecutter",
            List.of(ingredient("ingredient", "Input"), result("result", "Output")), List.of());
        register("minecraft:campfire_cooking", "Campfire", "minecraft:campfire",
            List.of(ingredient("ingredient", "Input"), result("result", "Output")),
            List.of(floatParam("experience", "XP", 0.35F, 0, 1000), intParam("cookingtime", "Ticks", 600, 1, 100000)));
        register("minecraft:smithing_transform", "Smithing", "minecraft:smithing_table",
            List.of(ingredient("template", "Template"), ingredient("base", "Base"), ingredient("addition", "Addition"),
                result("result", "Output")), List.of());
        register("minecraft:smithing_trim", "Smithing trim", "minecraft:smithing_table",
            List.of(ingredient("template", "Template"), ingredient("base", "Base"), ingredient("addition", "Addition")), List.of());

         
        createProcessing("create:milling", "Create milling", "create:millstone", 1, 4, true, false, false);
        createProcessing("create:crushing", "Create crushing", "create:crushing_wheel", 1, 4, true, false, false);
        createProcessing("create:cutting", "Create cutting", "create:mechanical_saw", 1, 4, true, false, false);
        createProcessing("create:pressing", "Create pressing", "create:mechanical_press", 1, 4, false, false, false);
        createProcessing("create:splashing", "Create washing", "minecraft:water_bucket", 1, 4, false, false, false);
        createProcessing("create:haunting", "Create haunting", "minecraft:soul_campfire", 1, 4, false, false, false);
        createProcessing("create:sandpaper_polishing", "Create polishing", "create:sand_paper", 1, 4, false, false, false);
        createProcessing("create:mixing", "Create mixing", "create:mechanical_mixer", 9, 4, false, true, true);
        createProcessing("create:compacting", "Create compacting", "create:basin", 9, 4, false, true, true);
        createProcessing("create:filling", "Create filling", "create:spout", 2, 1, false, true, false);
        createProcessing("create:emptying", "Create emptying", "create:item_drain", 1, 2, false, true, false);
        register("create:deploying", "Create deploying", "create:deployer",
            List.of(ingredients("ingredients", "Target+held", 2), results("results", "Outputs", 4).chance()),
            List.of(boolParam("keep_held_item", "Keep held", false)));
        register("create:item_application", "Create application", "create:andesite_casing",
            List.of(ingredients("ingredients", "Block+item", 2), results("results", "Outputs", 4).chance()),
            List.of(boolParam("keep_held_item", "Keep held", false)));

         
        mekanismItemToItem("mekanism:enriching", "Mekanism enriching", "mekanism:enrichment_chamber");
        mekanismItemToItem("mekanism:crushing", "Mekanism crushing", "mekanism:crusher");
        register("mekanism:sawing", "Mekanism sawing", "mekanism:precision_sawmill",
            List.of(mekInput("input", "Input"), result("main_output", "Main"), result("secondary_output", "Secondary").optional()),
            List.of(floatParam("secondary_chance", "Chance", 1F, 0, 1)));
        register("mekanism:combining", "Mekanism combining", "mekanism:combiner",
            List.of(mekInput("main_input", "Main"), mekInput("extra_input", "Extra"), result("output", "Output")), List.of());
        mekanismChemicalItem("mekanism:injecting", "Mekanism injecting", "mekanism:chemical_injection_chamber");
        mekanismChemicalItem("mekanism:purifying", "Mekanism purifying", "mekanism:purification_chamber");
        mekanismChemicalItem("mekanism:metallurgic_infusing", "Mekanism infusing", "mekanism:metallurgic_infuser");

         
        register("farmersdelight:cooking", "Farmer's Delight cooking pot", "farmersdelight:cooking_pot",
            List.of(ingredients("ingredients", "Inputs", 6), result("result", "Output")),
            List.of(floatParam("experience", "XP", 0F, 0, 1000), intParam("cookingtime", "Ticks", 200, 1, 100000)));
        register("farmersdelight:cutting", "Farmer's Delight cutting board", "farmersdelight:cutting_board",
            List.of(ingredients("ingredients", "Input", 1), results("result", "Outputs", 4).chance().style(SlotSpec.ResultStyle.NESTED)),
            List.of());

         
        String[][] reborn = {
            {"grinder", "Tech Reborn grinder", "techreborn:grinder"},
            {"compressor", "Tech Reborn compressor", "techreborn:compressor"},
            {"extractor", "Tech Reborn extractor", "techreborn:extractor"},
            {"alloy_smelter", "Tech Reborn alloy smelter", "techreborn:alloy_smelter"},
            {"centrifuge", "Tech Reborn centrifuge", "techreborn:industrial_centrifuge"},
            {"industrial_electrolyzer", "Tech Reborn electrolyzer", "techreborn:industrial_electrolyzer"},
            {"implosion_compressor", "Tech Reborn implosion", "techreborn:implosion_compressor"},
            {"vacuum_freezer", "Tech Reborn vacuum freezer", "techreborn:vacuum_freezer"},
            {"wire_mill", "Tech Reborn wire mill", "techreborn:wire_mill"},
            {"assembling_machine", "Tech Reborn assembler", "techreborn:assembly_machine"},
            {"industrial_grinder", "Tech Reborn industrial grinder", "techreborn:industrial_grinder"},
            {"industrial_sawmill", "Tech Reborn industrial sawmill", "techreborn:industrial_sawmill"},
        };
        for (String[] machine : reborn) {
            register("techreborn:" + machine[0], machine[1], machine[2],
                List.of(ingredients("ingredients", "Inputs", 6).counted("count", false), results("outputs", "Outputs", 6)),
                List.of(intParam("power", "EU/t", 2, 1, 1_000_000), intParam("time", "Ticks", 200, 1, 1_000_000)));
        }
        register("techreborn:blast_furnace", "Tech Reborn blast furnace", "techreborn:industrial_blast_furnace",
            List.of(ingredients("ingredients", "Inputs", 2).counted("count", false), results("outputs", "Outputs", 2)),
            List.of(intParam("power", "EU/t", 128, 1, 1_000_000), intParam("time", "Ticks", 200, 1, 1_000_000),
                intParam("heat", "Heat", 1000, 0, 100_000)));
    }

    private RecipeSchemas() {
    }

    private static void createProcessing(String type, String label, String icon, int inputs, int outputs, boolean time,
                                         boolean fluids, boolean heat) {
        SlotSpec in = ingredients("ingredients", inputs > 1 ? "Inputs" : "Input", inputs);
        SlotSpec out = results("results", outputs > 1 ? "Outputs" : "Output", outputs).chance();
        if (fluids) {
            in.fluids();
            out.fluids();
        }
        List<ParamSpec> params = new ArrayList<>();
        if (time) {
            params.add(intParam("processing_time", "Ticks", 100, 1, 100000));
        }
        if (heat) {
            params.add(enumParam("heat_requirement", "Heat", "none", "heated", "superheated"));
        }
        register(type, label, icon, List.of(in, out), params);
    }

     
    private static SlotSpec mekInput(String key, String label) {
        return ingredient(key, label).counted("count", true);
    }

    private static void mekanismItemToItem(String type, String label, String icon) {
        register(type, label, icon, List.of(mekInput("input", "Input"), result("output", "Output").counted("count", true)), List.of());
    }

    private static void mekanismChemicalItem(String type, String label, String icon) {
        register(type, label, icon, List.of(mekInput("item_input", "Input"), result("output", "Output").counted("count", true)),
            List.of(chemical("chemical_input", "Chemical"), boolParam("per_tick_usage", "Per tick", false)));
    }

    private static void register(String type, String label, String icon, List<SlotSpec> slots, List<ParamSpec> params) {
        SCHEMAS.put(type, new RecipeSchema(type, label, icon, List.copyOf(slots), List.copyOf(params)));
    }

     
    @Nullable
    public static RecipeSchema get(String typeId) {
        return SCHEMAS.get(typeId);
    }

     
    public static List<RecipeSchema> all() {
        return Collections.unmodifiableList(new ArrayList<>(SCHEMAS.values()));
    }
}
