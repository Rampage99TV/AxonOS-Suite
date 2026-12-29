package it.axonos.stages.server;

import it.axonos.stages.AxonStagesCommon;
import it.axonos.stages.LockableIngredient;
import it.axonos.stages.model.GeneratedRecipes;
import it.axonos.stages.model.LockType;
import it.axonos.stages.model.RecipeParts;
import it.axonos.stages.model.StageDefinition;
import it.axonos.stages.model.StageIndex;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


public final class RecipeLinks {

    public record Entry(RecipeHolder<?> recipe, List<StageDefinition> stages, Set<LockableIngredient> ingredients) {

        boolean isMadeOf(List<ItemStack> stacks) {
            boolean any = false;
            for (LockableIngredient part : ingredients) {
                if ((Object) part instanceof Ingredient ingredient && !ingredient.isEmpty()) {
                    if (stacks.stream().noneMatch(ingredient)) {
                        return false;
                    }
                    any = true;
                }
            }
            return any;
        }
    }

    public static final class Link {

        private final List<Entry> entries = new ArrayList<>(1);
        private final Map<String, List<List<StageDefinition>>> exceptions = new HashMap<>(0);
        private boolean shared;
        private boolean crafting;
        private boolean vanilla;

        @Nullable
        List<List<StageDefinition>> exceptions(String machineMod) {
            return exceptions.get(machineMod);
        }

        List<Entry> entries() {
            return entries;
        }

        boolean isShared() {
            return shared && !vanilla;
        }

        boolean isCrafting() {
            return crafting;
        }
    }

    private static final List<LockableIngredient> LINKED = new ArrayList<>();
    private static boolean complete;

    private RecipeLinks() {
    }

    static void clear() {
        LINKED.forEach(ingredient -> ingredient.axonos_stages$setLink(null));
        LINKED.clear();
    }

    private static List<RecipeHolder<?>> recipes(MinecraftServer server, Collection<RecipeHolder<?>> clientCopy) {
        GeneratedRecipes.Expanded expanded = GeneratedRecipes.expand(server.getRecipeManager().getRecipes());
        complete = expanded.complete();
        if (clientCopy.isEmpty()) {
            return expanded.recipes();
        }
        List<RecipeHolder<?>> result = new ArrayList<>(expanded.recipes());
        result.addAll(GeneratedRecipes.expand(clientCopy).recipes());
        return result;
    }

    private static boolean isVanilla(RecipeHolder<?> recipe) {
        ResourceLocation type = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.value().getType());
        return type != null && type.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE);
    }

    static boolean rebuild(MinecraftServer server, StageIndex index, Collection<RecipeHolder<?>> clientCopy) {
        clear();
        if (!index.hasRules(LockType.RECIPES)) {
            return true;
        }
        long start = System.nanoTime();
        List<RecipeHolder<?>> recipes = recipes(server, clientCopy);
        List<RecipeHolder<?>> free = new ArrayList<>();
        Set<ResourceLocation> locked = new HashSet<>();
        for (RecipeHolder<?> recipe : recipes) {
            List<StageDefinition> stages = index.recipe(recipe, server.registryAccess());
            if (stages.isEmpty()) {
                free.add(recipe);
                continue;
            }
            locked.add(recipe.id());
            Entry entry = new Entry(recipe, stages, RecipeParts.of(recipe.value()).ingredients());
            for (LockableIngredient ingredient : entry.ingredients()) {
                if ((Object) ingredient == Ingredient.EMPTY) {
                    continue;
                }
                Link link = link(ingredient);
                link.entries.add(entry);
                link.crafting |= recipe.value() instanceof CraftingRecipe;
                link.vanilla |= isVanilla(recipe);
            }
        }
        if (!LINKED.isEmpty()) {
            for (RecipeHolder<?> recipe : free) {
                if (isVanilla(recipe)) {
                    continue;
                }
                for (LockableIngredient ingredient : RecipeParts.of(recipe.value()).ingredients()) {
                    Link link = ingredient.axonos_stages$getLink();
                    if (link != null) {
                        link.shared = true;
                    }
                }
            }
        }
        if (index.hasRecipeExceptions()) {
            linkExceptions(server, index, recipes);
        }
        AxonStagesCommon.LOGGER.info("AxonOS Stages: {} recipes locked in {} ms", locked.size(), (System.nanoTime() - start) / 1_000_000);
        return complete;
    }

    private static void linkExceptions(MinecraftServer server, StageIndex index, List<RecipeHolder<?>> recipes) {
        index.lockedMachines().forEach((mod, all) -> {
            for (RecipeHolder<?> recipe : recipes) {
                List<StageDefinition> stages = index.recipe(recipe, server.registryAccess(), mod);
                if (stages.containsAll(all)) {
                    continue;
                }
                for (LockableIngredient ingredient : RecipeParts.of(recipe.value()).ingredients()) {
                    if ((Object) ingredient == Ingredient.EMPTY) {
                        continue;
                    }
                    link(ingredient).exceptions.computeIfAbsent(mod, key -> new ArrayList<>(1)).add(stages);
                }
            }
        });
    }

    private static Link link(LockableIngredient ingredient) {
        Link link = ingredient.axonos_stages$getLink();
        if (link == null) {
            link = new Link();
            ingredient.axonos_stages$setLink(link);
            LINKED.add(ingredient);
        }
        return link;
    }
}
