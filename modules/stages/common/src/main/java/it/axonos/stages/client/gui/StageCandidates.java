package it.axonos.stages.client.gui;

import it.axonos.core.platform.ModInfo;
import it.axonos.core.platform.Services;
import it.axonos.core.util.AxonRegistryHelper;
import it.axonos.stages.client.ClientRecipes;
import it.axonos.stages.client.ClientStages;
import it.axonos.stages.model.Selector;
import it.axonos.stages.model.StageDefinition;
import it.axonos.stages.model.StageIndex;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Supplier;


public final class StageCandidates {

    public enum Source {
        RECIPES("Recipes", "recipe"),
        OUTPUTS("By item", "item"),
        PROCESSES("Processes", "process"),
        ITEMS("Items", "item"),
        ITEM_TAGS("Tags"),
        BLOCKS("Blocks", "block"),
        BLOCK_TAGS("Tags"),
        MODS("Mods"),
        DIMENSIONS("Dimensions"),
        ADVANCEMENTS("Advancements"),
        ENTITIES("Mobs"),
        STAGES("Stages");

        private final String label;
        private final String noun;

        Source(String label) {
            this(label, "");
        }

        Source(String label, String noun) {
            this.label = label;
            this.noun = noun;
        }

        public boolean hasModFilter() {
            return !noun.isEmpty();
        }

        public String label() {
            return label;
        }
    }

    public record Candidate(String value, String name, String detail, Supplier<ItemStack> icon) {

        boolean matches(String query) {
            String text = name.toLowerCase(Locale.ROOT);
            for (String word : query.split("\\s+")) {
                boolean found = word.startsWith("@") && !value.startsWith("@")
                    ? isFrom(word.substring(1)) : value.contains(word) || text.contains(word);
                if (!found) {
                    return false;
                }
            }
            return true;
        }

        private boolean isFrom(String mod) {
            return mod().contains(mod) || modName(mod()).toLowerCase(Locale.ROOT).replace(" ", "").contains(mod);
        }

        String mod() {
            Selector selector = Selector.parse(value);
            if (selector == null) {
                return "";
            }
            int colon = selector.value().indexOf(':');
            return colon < 0 ? selector.value() : selector.value().substring(0, colon);
        }
    }

    private static final Map<String, String> MOD_NAMES = new HashMap<>();

    private StageCandidates() {
    }

    public static String modName(String mod) {
        if (MOD_NAMES.isEmpty()) {
            for (ModInfo info : Services.PLATFORM.getLoadedMods()) {
                MOD_NAMES.put(info.modId(), info.displayName());
            }
        }
        return MOD_NAMES.getOrDefault(mod, title(mod));
    }

    public static List<Candidate> mods(Source source, List<Candidate> candidates) {
        Map<String, List<Candidate>> byMod = new TreeMap<>();
        candidates.forEach(candidate -> byMod.computeIfAbsent(candidate.mod(), mod -> new ArrayList<>()).add(candidate));
        List<Candidate> result = new ArrayList<>();
        byMod.forEach((mod, found) -> result.add(new Candidate(mod, modName(mod), count(found.size(), source.noun), found.get(0).icon())));
        result.sort(Comparator.comparing(candidate -> candidate.name().toLowerCase(Locale.ROOT)));
        return result;
    }

    public static List<Candidate> load(Source source) {
        List<Candidate> result = new ArrayList<>();
        Minecraft minecraft = Minecraft.getInstance();
        switch (source) {
            case RECIPES -> {
                if (minecraft.level != null) {
                    for (RecipeHolder<?> recipe : ClientRecipes.all()) {
                        ItemStack output = StageIndex.resultOf(recipe, minecraft.level.registryAccess());
                        ItemStack icon = output.isEmpty() ? new ItemStack(Items.PAPER) : output;
                        result.add(new Candidate(recipe.id().identifier().toString(), recipeName(recipe, output), recipe.id().identifier().toString(), () -> icon));
                    }
                }
                result.sort(Comparator.comparing(Candidate::value));
            }
            case PROCESSES -> {
                if (minecraft.level != null) {
                    Map<Identifier, List<RecipeHolder<?>>> types = new TreeMap<>();
                    for (RecipeHolder<?> recipe : ClientRecipes.all()) {
                        Identifier type = AxonRegistryHelper.recipeTypeId(recipe.value().getType());
                        if (type != null) {
                            types.computeIfAbsent(type, key -> new ArrayList<>()).add(recipe);
                        }
                    }
                    types.forEach((type, recipes) -> {
                        ItemStack icon = processIcon(type, recipes.get(0));
                        result.add(new Candidate(Selector.TYPE_PREFIX + type, title(type.getPath()),
                            type + ", " + count(recipes.size(), "recipe"), () -> icon));
                    });
                }
            }
            case OUTPUTS -> {
                if (minecraft.level != null) {
                    Map<Item, Integer> made = new HashMap<>();
                    for (RecipeHolder<?> recipe : ClientRecipes.all()) {
                        ItemStack output = StageIndex.resultOf(recipe, minecraft.level.registryAccess());
                        if (!output.isEmpty()) {
                            made.merge(output.getItem(), 1, Integer::sum);
                        }
                    }
                    AxonRegistryHelper.allItems().forEach(item -> {
                        Integer amount = made.get(item);
                        if (amount != null) {
                            ItemStack stack = new ItemStack(item);
                            result.add(new Candidate(Selector.OUTPUT_PREFIX + AxonRegistryHelper.itemId(item), stack.getHoverName().getString(),
                                count(amount, "recipe") + ", " + AxonRegistryHelper.itemId(item), () -> stack));
                        }
                    });
                }
            }
            case ITEMS -> AxonRegistryHelper.allItems().forEach(item -> {
                String id = AxonRegistryHelper.itemId(item).toString();
                ItemStack stack = new ItemStack(item);
                result.add(new Candidate(id,
                    stack.getHoverName().getString(), id, () -> stack));
            });
            case ITEM_TAGS -> AxonRegistryHelper.allItemTags().forEach(tag -> {
                List<Item> items = AxonRegistryHelper.tagItems(tag);
                if (!items.isEmpty()) {
                    result.add(new Candidate("#" + tag.location(), "#" + tag.location(), count(items.size(), "item"),
                        () -> new ItemStack(items.get(0))));
                }
            });
            case BLOCKS -> BuiltInRegistries.BLOCK.stream()
                .filter(block -> block != Blocks.AIR && block != Blocks.CAVE_AIR && block != Blocks.VOID_AIR)
                .forEach(block -> {
                    String id = BuiltInRegistries.BLOCK.getKey(block).toString();
                    result.add(new Candidate(id, block.getName().getString(), id, () -> StageIcons.blockIcon(block)));
                });
            case BLOCK_TAGS -> BuiltInRegistries.BLOCK.getTags().forEach(tag -> {
                if (tag.size() > 0) {
                    result.add(new Candidate("#" + tag.key().location(), "#" + tag.key().location(),
                        count(tag.size(), "block"), () -> StageIcons.blockIcon(tag.get(0).value())));
                }
            });
            case MODS -> {
                Set<String> namespaces = new TreeSet<>();
                AxonRegistryHelper.allItems().forEach(item -> namespaces.add(AxonRegistryHelper.itemId(item).getNamespace()));
                for (String namespace : namespaces) {
                    result.add(new Candidate("@" + namespace, modName(namespace), "@" + namespace,
                        () -> new ItemStack(Items.BOOKSHELF)));
                }
            }
            case DIMENSIONS -> {
                if (minecraft.getConnection() != null) {
                    minecraft.getConnection().levels().stream().map(key -> key.identifier().toString()).sorted()
                        .forEach(id -> result.add(new Candidate(id, title(id), id, () -> StageIcons.dimension(id))));
                }
            }
            case ADVANCEMENTS -> {
                if (minecraft.getConnection() != null) {
                    for (AdvancementNode node : minecraft.getConnection().getAdvancements().getTree().nodes()) {
                        String id = node.holder().id().toString();
                        node.advancement().display().ifPresent(display ->
                            result.add(new Candidate(id, display.getTitle().getString(), id, () -> display.getIcon().create())));
                    }
                }
                result.sort(Comparator.comparing(Candidate::value));
            }
            case ENTITIES -> BuiltInRegistries.ENTITY_TYPE.stream().filter(type -> StageIcons.hasEgg(type) || type.getCategory() != MobCategory.MISC).forEach(type -> {
                    Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
                    result.add(new Candidate(id.toString(), type.getDescription().getString(), id.toString(), () -> StageIcons.entity(id)));
                });
            case STAGES -> {
                for (StageDefinition stage : ClientStages.index().stages()) {
                    result.add(new Candidate(stage.id, stage.displayName(), stage.id, () -> StageIcons.of(stage)));
                }
            }
        }
        return result;
    }

    private static String recipeName(RecipeHolder<?> recipe, ItemStack output) {
        Identifier type = AxonRegistryHelper.recipeTypeId(recipe.value().getType());
        return (output.isEmpty() ? title(recipe.id().identifier().getPath()) : output.getHoverName().getString())
            + (type == null ? "" : ", " + title(type.getPath()).toLowerCase(Locale.ROOT));
    }

    public static String recipeName(Identifier id) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? title(id.getPath()) : ClientRecipes.byId(id)
            .map(recipe -> recipeName(recipe, StageIndex.resultOf(recipe, minecraft.level.registryAccess())))
            .orElseGet(() -> title(id.getPath()));
    }

    public static ItemStack processMachine(Identifier type, RecipeHolder<?> example) {
        ItemStack symbol = processSymbol(example);
        if (!symbol.isEmpty() && (!symbol.is(Items.CRAFTING_TABLE) || type.getPath().contains("crafting"))) {
            return symbol;
        }
        return new ItemStack(BuiltInRegistries.ITEM.getValue(type));
    }

    public static ItemStack processIcon(Identifier type, RecipeHolder<?> example) {
        ItemStack machine = processMachine(type, example);
        if (!machine.isEmpty()) {
            return machine;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ItemStack output = minecraft.level == null ? ItemStack.EMPTY : StageIndex.resultOf(example, minecraft.level.registryAccess());
        return output.isEmpty() ? new ItemStack(Items.PAPER) : output;
    }

    private static ItemStack processSymbol(RecipeHolder<?> example) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return ItemStack.EMPTY;
        }
        ContextMap context = SlotDisplayContext.fromLevel(minecraft.level);
        return example.value().display().stream().map(display -> display.craftingStation().resolveForFirstStack(context))
            .filter(stack -> !stack.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
    }

    private static String count(int amount, String noun) {
        return amount + " " + noun + (amount == 1 ? "" : noun.endsWith("s") ? "es" : "s");
    }

    public static String title(String id) {
        String path = id.substring(id.indexOf(':') + 1);
        StringBuilder out = new StringBuilder();
        for (String word : path.split("[_/]")) {
            if (!word.isEmpty()) {
                out.append(out.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        return out.toString();
    }
}
