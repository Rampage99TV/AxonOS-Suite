package it.axonos.items.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import it.axonos.items.AxonItemsCommon;
import it.axonos.items.DisabledItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;


public final class RecipeFilter {

    private RecipeFilter() {
    }

    public static Map<ResourceLocation, JsonElement> withoutExtraOutputs(Map<ResourceLocation, JsonElement> recipes) {
        if (DisabledItems.server().isEmpty()) {
            return recipes;
        }
        Map<ResourceLocation, JsonElement> result = new HashMap<>(recipes);
        result.replaceAll((id, json) -> {
            try {
                return RecipeJson.withoutExtraOutputs(json, RecipeFilter::isDisabledId);
            } catch (RuntimeException e) {
                AxonItemsCommon.LOGGER.debug("Recipe {} keeps its outputs as they are", id, e);
                return json;
            }
        });
        return result;
    }

    private static boolean isDisabledId(String id) {
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        return parsed != null && BuiltInRegistries.ITEM.getOptional(parsed).filter(DisabledItems::containsOnServer).isPresent();
    }

    public static void apply(RecipeManager manager, HolderLookup.Provider registries) {
        if (DisabledItems.server().isEmpty()) {
            return;
        }
        Map<Ingredient, Boolean> known = new IdentityHashMap<>();
        List<RecipeHolder<?>> kept = new ArrayList<>();
        List<ResourceLocation> removed = new ArrayList<>();
        for (RecipeHolder<?> recipe : manager.getRecipes()) {
            if (isImpossible(recipe, registries, known)) {
                removed.add(recipe.id());
            } else {
                kept.add(recipe);
            }
        }
        if (!removed.isEmpty()) {
            manager.replaceRecipes(kept);
            AxonItemsCommon.LOGGER.info("AxonOS Items: {} recipes removed with the disabled items", removed.size());
            AxonItemsCommon.LOGGER.debug("Removed recipes: {}", removed);
        }
    }

    private static boolean isImpossible(RecipeHolder<?> holder, HolderLookup.Provider registries, Map<Ingredient, Boolean> known) {
        try {
            Recipe<?> recipe = holder.value();
            RecipeParts parts = RecipeParts.of(recipe);
            if (!(recipe instanceof SmithingTrimRecipe)) {
                ItemStack result = recipe.getResultItem(registries);
                if (result == null || result.isEmpty()) {
                    result = parts.firstStack();
                }
                if (!result.isEmpty() && DisabledItems.containsOnServer(result.getItem())) {
                    return true;
                }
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

    private static boolean cannotBeMet(Ingredient ingredient) {
        if (ingredient.isEmpty()) {
            return false;
        }
        boolean lost = false;
        for (ItemStack stack : ingredient.getItems()) {
            Item item = stack.getItem();
            if (DisabledItems.containsOnServer(item)) {
                lost = true;
            } else if (item != Items.BARRIER) {
                return false;
            }
        }
        return lost || namesOnlyLostItems(ingredient);
    }

    private static boolean namesOnlyLostItems(Ingredient ingredient) {
        JsonElement json = Ingredient.CODEC.encodeStart(JsonOps.INSTANCE, ingredient).result().orElse(null);
        if (json == null) {
            return false;
        }
        JsonArray options = new JsonArray();
        if (json.isJsonArray()) {
            options = json.getAsJsonArray();
        } else {
            options.add(json);
        }
        for (JsonElement option : options) {
            if (!(option instanceof JsonObject object) || !isLost(object)) {
                return false;
            }
        }
        return !options.isEmpty();
    }

    private static boolean isLost(JsonObject option) {
        if (option.has("tag") && option.get("tag").isJsonPrimitive()) {
            ResourceLocation tag = ResourceLocation.tryParse(option.get("tag").getAsString());
            return tag != null && ServerItems.wasEmptied(tag);
        }
        return option.has("item") && option.get("item").isJsonPrimitive() && isDisabledId(option.get("item").getAsString());
    }
}
