package it.axonos.recipes.client.screen;

import java.util.Optional;
import net.minecraft.core.HolderSet;
import it.axonos.core.util.AxonRegistryHelper;
import it.axonos.recipes.data.CustomRecipeEntry;
import it.axonos.recipes.data.RecipeKind;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.ItemStackTemplate;
import com.mojang.serialization.JsonOps;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

 
public final class RecipeImporter {

    private RecipeImporter() {
    }

     
    @Nullable
    public static RecipeKind kindOf(Recipe<?> recipe) {
        try {
            RecipeSerializer<?> serializer = recipe.getSerializer();
            if (serializer == ShapedRecipe.SERIALIZER && recipe instanceof ShapedRecipe shaped
                && shaped.getWidth() <= 3 && shaped.getHeight() <= 3) {
                return RecipeKind.SHAPED;
            }
            if (serializer == ShapelessRecipe.SERIALIZER && recipe instanceof ShapelessRecipe
                && recipe.placementInfo().ingredients().size() <= 9) {
                return RecipeKind.SHAPELESS;
            }
            if (recipe instanceof AbstractCookingRecipe) {
                if (serializer == SmeltingRecipe.SERIALIZER) {
                    return RecipeKind.SMELTING;
                }
                if (serializer == BlastingRecipe.SERIALIZER) {
                    return RecipeKind.BLASTING;
                }
                if (serializer == SmokingRecipe.SERIALIZER) {
                    return RecipeKind.SMOKING;
                }
            }
        } catch (RuntimeException e) {
             
        }
        return null;
    }

     
    public static boolean isSpecial(Recipe<?> recipe) {
        try {
             
             
            return recipe instanceof net.minecraft.world.item.crafting.CustomRecipe;
        } catch (RuntimeException e) {
            return true;
        }
    }

     
    public static ItemStack safeResult(Recipe<?> recipe, HolderLookup.Provider registries) {
        try {
             
            com.google.gson.JsonElement json = Recipe.DIRECT_CODEC.encodeStart(registries.createSerializationContext(JsonOps.INSTANCE), recipe)
                .result().orElse(null);
            if (json == null || !json.isJsonObject() || !json.getAsJsonObject().has("result")) {
                return ItemStack.EMPTY;
            }
            return ItemStackTemplate.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), json.getAsJsonObject().get("result"))
                .result().map(ItemStackTemplate::create).orElse(ItemStack.EMPTY);
        } catch (RuntimeException e) {
            return ItemStack.EMPTY;
        }
    }

     
    public static List<Ingredient> safeIngredients(Recipe<?> recipe) {
        try {
            List<Ingredient> ingredients = recipe.placementInfo().ingredients();
            return ingredients == null ? List.of() : ingredients.stream().filter(i -> i != null && !i.isEmpty()).toList();
        } catch (RuntimeException e) {
            return List.of();
        }
    }

     
    public static String typeId(Recipe<?> recipe) {
        try {
            Identifier id = AxonRegistryHelper.recipeTypeId(recipe.getType());
            if (id == null) {
                id = AxonRegistryHelper.recipeSerializerId(recipe.getSerializer());
            }
            return id == null ? "unknown" : id.toString();
        } catch (RuntimeException e) {
            return "unknown";
        }
    }

     
    public static String serializerId(Recipe<?> recipe) {
        try {
            Identifier id = AxonRegistryHelper.recipeSerializerId(recipe.getSerializer());
            return id == null ? "unknown" : id.toString();
        } catch (RuntimeException e) {
            return "unknown";
        }
    }

     
    public static java.util.Collection<RecipeHolder<?>> clientRecipes(@Nullable net.minecraft.world.level.Level level) {
        return level == null ? List.of() : it.axonos.recipes.client.ClientRecipes.all();
    }

     
    public static ItemStack[] items(Ingredient ingredient) {
        return ingredient.items().map(ItemStack::new).toArray(ItemStack[]::new);
    }

     
    public static ItemStack displayStack(Ingredient ingredient) {
        ItemStack[] stacks = items(ingredient);
        if (stacks.length == 0) {
            return ItemStack.EMPTY;
        }
        return stacks[(int) (net.minecraft.util.Util.getMillis() / 1000L % stacks.length)];
    }

     
    @Nullable
    public static CustomRecipeEntry fromHolder(RecipeHolder<?> holder, HolderLookup.Provider registries) {
        Recipe<?> recipe = holder.value();
        RecipeKind kind = kindOf(recipe);
        if (kind == null) {
            return null;
        }
        CustomRecipeEntry entry = new CustomRecipeEntry(holder.id().identifier().toString(), kind);
        entry.setGroup(recipe.group());
        ItemStack result = safeResult(recipe, registries);
        if (!result.isEmpty()) {
            entry.setResult(AxonRegistryHelper.itemId(result.getItem()).toString());
            entry.setCount(result.getCount());
        }
        List<Ingredient> ingredients = recipe.placementInfo().ingredients();
        switch (kind) {
            case SHAPED -> {
                ShapedRecipe shaped = (ShapedRecipe) recipe;
                List<java.util.Optional<Ingredient>> grid = shaped.getIngredients();
                for (int row = 0; row < shaped.getHeight() && row < 3; row++) {
                    for (int col = 0; col < shaped.getWidth() && col < 3; col++) {
                        int index = row * shaped.getWidth() + col;
                        if (index < grid.size() && grid.get(index).isPresent()) {
                            entry.setIngredient(row * 3 + col, ingredientString(grid.get(index).get()));
                        }
                    }
                }
            }
            case SHAPELESS -> {
                for (int i = 0; i < Math.min(9, ingredients.size()); i++) {
                    entry.setIngredient(i, ingredientString(ingredients.get(i)));
                }
            }
            default -> {
                AbstractCookingRecipe cooking = (AbstractCookingRecipe) recipe;
                entry.setIngredient(0, ingredientString(cooking.input()));
                entry.setExperience(cooking.experience());
                entry.setCookingTime(cooking.cookingTime());
            }
        }
        return entry;
    }

     
    public static String ingredientString(Ingredient ingredient) {
         
        if (ingredient.display() instanceof SlotDisplay.TagSlotDisplay(HolderSet<Item> holders)) {
            Optional<TagKey<Item>> tag = holders.unwrapKey();
            if (tag.isPresent()) {
                return CustomRecipeEntry.TAG_PREFIX + tag.get().location();
            }
        }
        ItemStack[] stacks = items(ingredient);
        if (stacks.length == 0) {
            return "";
        }
        if (stacks.length > 1) {
            String tag = inferTag(stacks);
            if (tag != null) {
                return tag;
            }
        }
        return AxonRegistryHelper.itemId(stacks[0].getItem()).toString();
    }

    @Nullable
    private static String inferTag(ItemStack[] stacks) {
        Set<Item> wanted = new HashSet<>();
        Arrays.stream(stacks).forEach(stack -> wanted.add(stack.getItem()));
        for (TagKey<Item> tag : AxonRegistryHelper.tagsOf(stacks[0])) {
            List<Item> items = AxonRegistryHelper.tagItems(tag);
            if (items.size() == wanted.size() && wanted.containsAll(items)) {
                return CustomRecipeEntry.TAG_PREFIX + tag.location();
            }
        }
        return null;
    }
}
