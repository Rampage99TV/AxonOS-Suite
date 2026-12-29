package it.axonos.items.server;

import com.mojang.datafixers.util.Either;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;


final class RecipeParts {

    private static final int MAX_DEPTH = 8;
    private static final int MAX_OBJECTS = 1024;
    private static final String[] OPAQUE = {"java.", "javax.", "jdk.", "sun.", "org.slf4j.", "com.google.gson.", "com.mojang.serialization.",
        "net.minecraft.core.", "net.minecraft.tags.", "net.minecraft.network.", "net.minecraft.resources.", "net.minecraft.server.",
        "net.minecraft.world.level.", "net.minecraft.world.entity.", "net.minecraft.advancements."};

    private static final ClassValue<Field[]> FIELDS = new ClassValue<>() {
        @Override
        protected Field[] computeValue(Class<?> type) {
            return readable(type);
        }
    };

    private final Set<Ingredient> ingredients = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Object> visited = Collections.newSetFromMap(new IdentityHashMap<>());
    private ItemStack firstStack = ItemStack.EMPTY;

    private RecipeParts() {
    }

    static RecipeParts of(Recipe<?> recipe) {
        RecipeParts parts = new RecipeParts();
        parts.visit(recipe, 0);
        try {
            parts.visit(recipe.placementInfo().ingredients(), 0);
        } catch (RuntimeException ignored) {
            return parts;
        }
        return parts;
    }

    Set<Ingredient> ingredients() {
        return ingredients;
    }

    ItemStack firstStack() {
        return firstStack;
    }

    private void visit(Object value, int depth) {
        if (value == null || depth > MAX_DEPTH || visited.size() > MAX_OBJECTS) {
            return;
        }
        if (value instanceof ItemStack stack) {
            if (firstStack.isEmpty()) {
                firstStack = stack;
            }
            return;
        }
        if (value instanceof ItemStackTemplate template) {
            if (firstStack.isEmpty()) {
                firstStack = template.create();
            }
            return;
        }
        if (value instanceof Optional<?> optional) {
            optional.ifPresent(inner -> visit(inner, depth + 1));
            return;
        }
        if (value instanceof Ingredient ingredient) {
            ingredients.add(ingredient);
            return;
        }
        if (value instanceof Either<?, ?> either) {
            either.ifLeft(inner -> visit(inner, depth + 1)).ifRight(inner -> visit(inner, depth + 1));
            return;
        }
        if (!(value instanceof Collection<?>) && !(value instanceof Map<?, ?>) && !(value instanceof Object[]) && isOpaque(value.getClass())
            || !visited.add(value)) {
            return;
        }
        if (value instanceof Map<?, ?> map) {
            map.values().forEach(inner -> visit(inner, depth + 1));
        } else if (value instanceof Collection<?> collection) {
            collection.forEach(inner -> visit(inner, depth + 1));
        } else if (value instanceof Object[] array) {
            for (Object inner : array) {
                visit(inner, depth + 1);
            }
        } else {
            for (Field field : FIELDS.get(value.getClass())) {
                try {
                    visit(field.get(value), depth + 1);
                } catch (IllegalAccessException ignored) {
                    continue;
                }
            }
        }
    }

    private static boolean isOpaque(Class<?> type) {
        if (type.isEnum() || type.isHidden() || type.isPrimitive()) {
            return true;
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
