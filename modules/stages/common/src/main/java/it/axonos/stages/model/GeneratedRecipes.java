package it.axonos.stages.model;

import it.axonos.stages.LockableIngredient;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;


public final class GeneratedRecipes {

    public record Expanded(List<RecipeHolder<?>> recipes, boolean complete) {
    }

    private static final String LIST_METHOD = "getSubRecipes";

    private static final ClassValue<Optional<Method>> LISTS = new ClassValue<>() {
        @Override
        protected Optional<Method> computeValue(Class<?> type) {
            try {
                Method method = type.getMethod(LIST_METHOD);
                method.setAccessible(true);
                return Collection.class.isAssignableFrom(method.getReturnType()) ? Optional.of(method) : Optional.empty();
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                return Optional.empty();
            }
        }
    };

    private GeneratedRecipes() {
    }

    public static Expanded expand(Collection<? extends RecipeHolder<?>> recipes) {
        List<RecipeHolder<?>> result = new ArrayList<>(recipes.size());
        boolean complete = true;
        for (RecipeHolder<?> recipe : recipes) {
            Method list = LISTS.get(recipe.value().getClass()).orElse(null);
            if (list == null) {
                result.add(recipe);
                continue;
            }
            try {
                addAll(recipe.id().identifier(), (Collection<?>) list.invoke(recipe.value()), result);
            } catch (ReflectiveOperationException | RuntimeException e) {
                complete = false;
            }
        }
        return new Expanded(result, complete);
    }

    private static void addAll(Identifier parent, Collection<?> generated, List<RecipeHolder<?>> into) {
        Set<Identifier> used = new HashSet<>();
        for (Object value : generated) {
            if (value instanceof Recipe<?> recipe) {
                Identifier base = parent.withSuffix("/" + inputOf(recipe));
                Identifier id = base;
                for (int copy = 2; !used.add(id); copy++) {
                    id = base.withSuffix("/" + copy);
                }
                into.add(new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, id), recipe));
            }
        }
    }

    private static String inputOf(Recipe<?> recipe) {
        for (LockableIngredient part : RecipeParts.of(recipe).ordered()) {
            if ((Object) part instanceof Ingredient ingredient) {
                Identifier item = ingredient.items().findFirst().map(holder -> BuiltInRegistries.ITEM.getKey(holder.value())).orElse(null);
                if (item != null) {
                    return item.getNamespace() + "/" + item.getPath();
                }
            }
        }
        return "recipe";
    }
}
