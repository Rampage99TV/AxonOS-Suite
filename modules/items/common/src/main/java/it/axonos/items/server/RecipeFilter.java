package it.axonos.items.server;

import com.google.gson.JsonElement;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.DynamicOps;
import it.axonos.items.AxonItemsCommon;
import it.axonos.items.DisabledItems;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;


public final class RecipeFilter {

    private RecipeFilter() {
    }

    public static <A> Decoder<A> withoutExtraOutputs(Decoder<A> decoder) {
        if (DisabledItems.server().isEmpty()) {
            return decoder;
        }
        return new Decoder<>() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> DataResult<Pair<A, T>> decode(DynamicOps<T> ops, T input) {
                return decoder.decode(ops, input instanceof JsonElement json ? (T) strip(json) : input);
            }
        };
    }

    private static JsonElement strip(JsonElement recipe) {
        try {
            return RecipeJson.withoutExtraOutputs(recipe, RecipeFilter::isDisabledId);
        } catch (RuntimeException e) {
            AxonItemsCommon.LOGGER.debug("A recipe keeps its outputs as they are", e);
            return recipe;
        }
    }

    private static boolean isDisabledId(String id) {
        Identifier parsed = Identifier.tryParse(id);
        return parsed != null && BuiltInRegistries.ITEM.getOptional(parsed).filter(DisabledItems::containsOnServer).isPresent();
    }

    public static Set<Recipe<?>> impossible(RecipeMap recipes) {
        if (DisabledItems.server().isEmpty()) {
            return Set.of();
        }
        Map<Ingredient, Boolean> known = new IdentityHashMap<>();
        Set<Recipe<?>> removed = Collections.newSetFromMap(new IdentityHashMap<>());
        List<Identifier> ids = new ArrayList<>();
        for (RecipeHolder<?> recipe : recipes.values()) {
            if (isImpossible(recipe, known)) {
                removed.add(recipe.value());
                ids.add(recipe.id().identifier());
            }
        }
        if (!removed.isEmpty()) {
            AxonItemsCommon.LOGGER.info("AxonOS Items: {} recipes removed with the disabled items", ids.size());
            AxonItemsCommon.LOGGER.debug("Removed recipes: {}", ids);
        }
        return removed;
    }

    private static boolean isImpossible(RecipeHolder<?> holder, Map<Ingredient, Boolean> known) {
        try {
            Recipe<?> recipe = holder.value();
            RecipeParts parts = RecipeParts.of(recipe);
            if (!(recipe instanceof SmithingTrimRecipe) && isDisabledResult(recipe, parts)) {
                return true;
            }
            for (Ingredient ingredient : parts.ingredients()) {
                if (known.computeIfAbsent(ingredient, RecipeFilter::cannotBeMet)) {
                    return true;
                }
            }
        } catch (RuntimeException | LinkageError e) {
            AxonItemsCommon.LOGGER.debug("Recipe {} could not be checked", holder.id(), e);
        }
        return false;
    }

    private static boolean isDisabledResult(Recipe<?> recipe, RecipeParts parts) {
        List<Item> shown = new ArrayList<>();
        for (RecipeDisplay display : recipe.display()) {
            if (display.result() instanceof SlotDisplay.ItemStackSlotDisplay result) {
                shown.add(result.stack().item().value());
            } else if (display.result() instanceof SlotDisplay.ItemSlotDisplay result) {
                shown.add(result.item().value());
            }
        }
        if (!shown.isEmpty()) {
            return shown.stream().allMatch(DisabledItems::containsOnServer);
        }
        ItemStack result = parts.firstStack();
        return !result.isEmpty() && DisabledItems.containsOnServer(result.getItem());
    }

    private static boolean cannotBeMet(Ingredient ingredient) {
        List<Item> choices = ingredient.items().map(Holder::value).toList();
        return choices.isEmpty() ? namesOnlyLostItems(ingredient.display()) : choices.stream().allMatch(DisabledItems::containsOnServer);
    }

    private static boolean namesOnlyLostItems(SlotDisplay display) {
        return switch (display) {
            case SlotDisplay.TagSlotDisplay tag -> tag.tag().unwrapKey().filter(key -> ServerItems.wasEmptied(key.location())).isPresent();
            case SlotDisplay.ItemSlotDisplay item -> DisabledItems.containsOnServer(item.item().value());
            case SlotDisplay.Composite choices -> !choices.contents().isEmpty()
                && choices.contents().stream().allMatch(RecipeFilter::namesOnlyLostItems);
            default -> false;
        };
    }
}
