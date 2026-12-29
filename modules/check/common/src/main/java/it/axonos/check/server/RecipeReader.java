package it.axonos.check.server;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.JsonOps;
import it.axonos.check.analysis.RecipeFacts;
import it.axonos.check.analysis.RecipeJson;
import it.axonos.core.util.AxonRegistryHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;


final class RecipeReader {

    private static final int MAX_DEPTH = 8;
    private static final int MAX_OBJECTS = 1024;
    private static final String[] OPAQUE = {"java.", "javax.", "jdk.", "sun.", "org.slf4j.", "com.google.gson.", "com.mojang.serialization.",
        "net.minecraft."};
    private static final List<Class<?>> TRANSPARENT = List.of(Recipe.class, ShapedRecipePattern.class);

    private static final String TRANSITIONAL = "transitional_item";

    private static final ClassValue<Field[]> FIELDS = new ClassValue<>() {
        @Override
        protected Field[] computeValue(Class<?> type) {
            return readable(type);
        }
    };

    private final RegistryOps<JsonElement> ops;

    RecipeReader(HolderLookup.Provider registries) {
        this.ops = registries.createSerializationContext(JsonOps.INSTANCE);
    }

    @Nullable
    RecipeFacts read(RecipeHolder<?> holder) {
        Recipe<?> recipe = holder.value();
        if (recipe instanceof CustomRecipe || recipe instanceof SmithingTrimRecipe) {
            return null;
        }
        JsonObject json = encode(recipe);
        RecipeFacts.Shape shape = shape(recipe, json);
        List<Set<String>> slots = new ArrayList<>();
        int width = 0;
        if (recipe instanceof ShapedRecipe shaped && shape == RecipeFacts.Shape.SHAPED) {
            width = shaped.getWidth();
            shaped.getIngredients().forEach(ingredient -> slots.add(ingredient.map(RecipeReader::options).orElse(Set.of())));
        } else {
            Parts parts = new Parts(recipe instanceof ShapelessRecipe);
            parts.visit(recipe, 0);
            parts.ingredients.forEach(ingredient -> slots.add(options(ingredient)));
        }
        Set<String> outputs = outputs(recipe, json);
        if (json != null) {
            RecipeJson.outputs(json).tags().stream().map(PackIndex::tagItems).forEach(slots::remove);
        }
        if (json != null && json.get(TRANSITIONAL) instanceof JsonObject transitional && transitional.has("id")) {
            String unfinished = transitional.get("id").getAsString();
            slots.removeIf(options -> options.contains(unfinished));
            outputs.add(unfinished);
        }
        Identifier type = AxonRegistryHelper.recipeTypeId(recipe.getType());
        String icon = outputs.stream().findFirst().orElse("");
        String inputKey = json == null ? "" : RecipeJson.inputKey(json);
        String outputKey = json == null ? icon : RecipeJson.outputKey(json);
        return new RecipeFacts(holder.id().identifier().toString(), type == null ? "" : type.toString(), shape, width, slots, outputs, icon, inputKey, outputKey);
    }

    @Nullable
    private JsonObject encode(Recipe<?> recipe) {
        try {
            return Recipe.DIRECT_CODEC.encodeStart(ops, recipe).result().filter(JsonElement::isJsonObject).map(JsonElement::getAsJsonObject).orElse(null);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static RecipeFacts.Shape shape(Recipe<?> recipe, @Nullable JsonObject json) {
        if (recipe instanceof StonecutterRecipe) {
            return RecipeFacts.Shape.CHOICE;
        }
        if (json == null || RecipeJson.hasSpecialIngredients(json)) {
            return RecipeFacts.Shape.OPAQUE;
        }
        if (recipe.getClass() == ShapedRecipe.class) {
            return RecipeFacts.Shape.SHAPED;
        }
        if (recipe.getClass() == ShapelessRecipe.class) {
            return RecipeFacts.Shape.SHAPELESS;
        }
        boolean vanilla = recipe instanceof AbstractCookingRecipe && (recipe.getType() == RecipeType.SMELTING
            || recipe.getType() == RecipeType.BLASTING || recipe.getType() == RecipeType.SMOKING || recipe.getType() == RecipeType.CAMPFIRE_COOKING);
        return vanilla || recipe.getClass() == SmithingTransformRecipe.class ? RecipeFacts.Shape.ORDERED : RecipeFacts.Shape.OPAQUE;
    }

    private static Set<String> outputs(Recipe<?> recipe, @Nullable JsonObject json) {
        Set<String> result = new LinkedHashSet<>();
        if (json != null) {
            RecipeJson.Outputs outputs = RecipeJson.outputs(json);
            outputs.items().stream().filter(id -> AxonRegistryHelper.item(id).isPresent()).forEach(result::add);
            outputs.tags().forEach(tag -> result.addAll(PackIndex.tagItems(tag)));
        }
        if (result.isEmpty()) {
            Parts parts = new Parts(false);
            parts.visit(recipe, 0);
            parts.items.forEach(item -> result.add(AxonRegistryHelper.itemId(item).toString()));
        }
        return result;
    }

    private static Set<String> options(Ingredient ingredient) {
        Set<String> result = new LinkedHashSet<>();
        ingredient.items().map(Holder::value).filter(item -> item != Items.AIR && item != Items.BARRIER)
            .forEach(item -> result.add(AxonRegistryHelper.itemId(item).toString()));
        return result.isEmpty() ? Set.of(PackIndex.NOTHING) : result;
    }

    private static final class Parts {

        private final List<Ingredient> ingredients = new ArrayList<>();
        private final List<Item> items = new ArrayList<>();
        private final Set<Object> visited = Collections.newSetFromMap(new IdentityHashMap<>());

        private final boolean repeats;

        private Parts(boolean repeats) {
            this.repeats = repeats;
        }

        private void visit(@Nullable Object value, int depth) {
            if (value == null || depth > MAX_DEPTH || visited.size() > MAX_OBJECTS) {
                return;
            }
            if (value instanceof ItemStack stack) {
                if (!stack.isEmpty()) {
                    items.add(stack.getItem());
                }
            } else if (value instanceof ItemStackTemplate template) {
                items.add(template.item().value());
            } else if (value instanceof Ingredient ingredient) {
                if (visited.add(ingredient) || repeats) {
                    ingredients.add(ingredient);
                }
            } else if (value instanceof Optional<?> optional) {
                optional.ifPresent(inner -> visit(inner, depth + 1));
            } else if (value instanceof Either<?, ?> either) {
                either.ifLeft(inner -> visit(inner, depth + 1)).ifRight(inner -> visit(inner, depth + 1));
            } else if (value instanceof Map<?, ?> map) {
                if (visited.add(value)) {
                    map.values().forEach(inner -> visit(inner, depth + 1));
                }
            } else if (value instanceof Collection<?> collection) {
                if (visited.add(value)) {
                    collection.forEach(inner -> visit(inner, depth + 1));
                }
            } else if (value instanceof Object[] array) {
                for (Object inner : array) {
                    visit(inner, depth + 1);
                }
            } else if (!isOpaque(value.getClass()) && visited.add(value)) {
                for (Field field : FIELDS.get(value.getClass())) {
                    try {
                        visit(field.get(value), depth + 1);
                    } catch (IllegalAccessException ignored) {
                        continue;
                    }
                }
            }
        }
    }

    private static boolean isOpaque(Class<?> type) {
        if (type.isEnum() || type.isPrimitive()) {
            return true;
        }
        if (TRANSPARENT.stream().anyMatch(open -> open.isAssignableFrom(type))) {
            return false;
        }
        for (String prefix : OPAQUE) {
            if (type.getName().startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static Field[] readable(Class<?> type) {
        List<Field> result = new ArrayList<>();
        for (Class<?> owner = type; owner != null && owner != Object.class; owner = owner.getSuperclass()) {
            for (Field field : owner.getDeclaredFields()) {
                Class<?> kind = field.getType();
                if (Modifier.isStatic(field.getModifiers()) || kind.isPrimitive() || kind == String.class || kind.isEnum()) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    result.add(field);
                } catch (RuntimeException ignored) {
                    continue;
                }
            }
        }
        return result.toArray(Field[]::new);
    }
}
