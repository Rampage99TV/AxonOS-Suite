package it.axonos.stages.client;

import it.axonos.core.util.AxonRegistryHelper;
import it.axonos.stages.AxonStagesCommon;
import it.axonos.stages.client.gui.StageCandidates;
import it.axonos.stages.model.Selector;
import it.axonos.stages.model.StageIndex;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;


public final class Machines {

    public record Process(ResourceLocation type, List<ItemStack> machines, int recipes) {
    }

    public interface Collector {
        void add(RecipeHolder<?> recipe, Collection<Item> machines);
    }

    private static final Map<String, List<Item>> VANILLA = Map.of(
        "crafting", List.of(Items.CRAFTING_TABLE, Items.CRAFTER),
        "smelting", List.of(Items.FURNACE),
        "blasting", List.of(Items.BLAST_FURNACE),
        "smoking", List.of(Items.SMOKER),
        "campfire_cooking", List.of(Items.CAMPFIRE, Items.SOUL_CAMPFIRE),
        "stonecutting", List.of(Items.STONECUTTER),
        "smithing", List.of(Items.SMITHING_TABLE));

    private static final Map<ResourceLocation, Set<Item>> BY_RECIPE = new HashMap<>();
    private static final Map<ResourceLocation, Set<Item>> BY_TYPE = new HashMap<>();
    private static final Map<ResourceLocation, List<RecipeHolder<?>>> RECIPES = new LinkedHashMap<>();
    private static final Map<Item, List<RecipeHolder<?>>> MADE_BY = new HashMap<>();
    private static final Map<String, List<Process>> FOUND = new HashMap<>();

    @Nullable
    private static List<RecipeHolder<?>> known;
    @Nullable
    private static Consumer<Collector> viewer;

    private Machines() {
    }

    public static void setViewer(@Nullable Consumer<Collector> source) {
        viewer = source;
        known = null;
    }

    public static List<Process> of(@Nullable Selector selector) {
        if (selector == null || selector.kind() == Selector.Kind.MOD) {
            return List.of();
        }
        refresh();
        return FOUND.computeIfAbsent(selector.kind() + " " + selector.value(), key -> find(selector));
    }

    private static List<Process> find(Selector selector) {
        ResourceLocation id = ResourceLocation.parse(selector.value());
        return switch (selector.kind()) {
            case ID -> group(ClientRecipes.byId(id).map(List::<RecipeHolder<?>>of).orElse(List.of()));
            case TYPE -> {
                List<RecipeHolder<?>> recipes = RECIPES.getOrDefault(id, List.of());
                yield recipes.isEmpty() ? List.of() : List.of(process(id, ofType(id, recipes.get(0)), recipes.size()));
            }
            case OUTPUT -> group(AxonRegistryHelper.item(id).map(MADE_BY::get).orElse(List.of()));
            case TAG -> {
                List<RecipeHolder<?>> recipes = new ArrayList<>();
                MADE_BY.forEach((item, made) -> {
                    if (StageIndex.itemInTag(item, id)) {
                        recipes.addAll(made);
                    }
                });
                yield group(recipes);
            }
            case MOD -> List.of();
        };
    }

    private static List<Process> group(List<RecipeHolder<?>> recipes) {
        Map<ResourceLocation, Set<Item>> machines = new LinkedHashMap<>();
        Map<ResourceLocation, Integer> amounts = new HashMap<>();
        for (RecipeHolder<?> recipe : recipes) {
            ResourceLocation type = AxonRegistryHelper.recipeTypeId(recipe.value().getType());
            if (type != null) {
                machines.computeIfAbsent(type, key -> new LinkedHashSet<>()).addAll(ofRecipe(type, recipe));
                amounts.merge(type, 1, Integer::sum);
            }
        }
        List<Process> result = new ArrayList<>();
        machines.forEach((type, items) -> result.add(process(type, items, amounts.get(type))));
        return result;
    }

    private static Process process(ResourceLocation type, Collection<Item> machines, int recipes) {
        return new Process(type, machines.stream().map(ItemStack::new).toList(), recipes);
    }

    private static Collection<Item> ofRecipe(ResourceLocation type, RecipeHolder<?> recipe) {
        Set<Item> shown = BY_RECIPE.get(recipe.id());
        if (shown == null) {
            return ofType(type, recipe);
        }
        Set<Item> machines = new LinkedHashSet<>(vanilla(type));
        machines.addAll(shown);
        return machines;
    }

    private static Collection<Item> ofType(ResourceLocation type, RecipeHolder<?> example) {
        Set<Item> machines = new LinkedHashSet<>(vanilla(type));
        machines.addAll(BY_TYPE.getOrDefault(type, Set.of()));
        if (machines.isEmpty()) {
            ItemStack machine = StageCandidates.processMachine(type, example);
            if (!machine.isEmpty()) {
                machines.add(machine.getItem());
            }
        }
        return machines;
    }

    private static List<Item> vanilla(ResourceLocation type) {
        return type.getNamespace().equals("minecraft") ? VANILLA.getOrDefault(type.getPath(), List.of()) : List.of();
    }

    private static void refresh() {
        List<RecipeHolder<?>> recipes = ClientRecipes.all();
        Minecraft minecraft = Minecraft.getInstance();
        if (recipes == known || minecraft.level == null) {
            return;
        }
        known = recipes;
        BY_RECIPE.clear();
        BY_TYPE.clear();
        RECIPES.clear();
        MADE_BY.clear();
        FOUND.clear();
        if (viewer != null) {
            try {
                viewer.accept((recipe, machines) -> {
                    if (!machines.isEmpty()) {
                        BY_RECIPE.computeIfAbsent(recipe.id(), id -> new LinkedHashSet<>()).addAll(machines);
                    }
                });
            } catch (RuntimeException | LinkageError e) {
                AxonStagesCommon.LOGGER.warn("Could not read the machines from the recipe viewer", e);
            }
        }
        for (RecipeHolder<?> recipe : recipes) {
            ResourceLocation type = AxonRegistryHelper.recipeTypeId(recipe.value().getType());
            if (type == null) {
                continue;
            }
            RECIPES.computeIfAbsent(type, key -> new ArrayList<>()).add(recipe);
            ItemStack output = StageIndex.resultOf(recipe, minecraft.level.registryAccess());
            if (!output.isEmpty()) {
                MADE_BY.computeIfAbsent(output.getItem(), item -> new ArrayList<>()).add(recipe);
            }
            Set<Item> shown = BY_RECIPE.get(recipe.id());
            if (shown != null) {
                BY_TYPE.computeIfAbsent(type, key -> new LinkedHashSet<>(shown)).retainAll(shown);
            }
        }
    }
}
