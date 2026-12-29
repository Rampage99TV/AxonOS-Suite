package it.axonos.stages.model;

import com.mojang.datafixers.util.Either;
import it.axonos.stages.LockableIngredient;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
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


public final class RecipeParts {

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

    private final Set<LockableIngredient> ingredients = Collections.newSetFromMap(new IdentityHashMap<>());
    private final List<LockableIngredient> ordered = new ArrayList<>();
    private final List<ItemStack> stacks = new ArrayList<>();
    private final List<ItemStack> items = new ArrayList<>();
    private final Set<Object> visited = Collections.newSetFromMap(new IdentityHashMap<>());

    private RecipeParts() {
    }

    public static RecipeParts of(Recipe<?> recipe) {
        RecipeParts parts = new RecipeParts();
        parts.visit(recipe, 0);
        try {
            parts.visit(recipe.placementInfo().ingredients(), 0);
        } catch (RuntimeException ignored) {
            return parts;
        }
        return parts;
    }

    public Set<LockableIngredient> ingredients() {
        return ingredients;
    }

    public List<LockableIngredient> ordered() {
        return ordered;
    }

    public ItemStack firstStack() {
        if (!stacks.isEmpty()) {
            return stacks.get(0);
        }
        return items.isEmpty() ? ItemStack.EMPTY : items.get(0);
    }

    private void visit(Object value, int depth) {
        if (value == null || depth > MAX_DEPTH || visited.size() > MAX_OBJECTS) {
            return;
        }
        if (value instanceof ItemStack stack) {
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
            return;
        }
        if (value instanceof ItemStackTemplate template) {
            visit(template.create(), depth + 1);
            return;
        }
        if (value instanceof Holder<?> holder) {
            if (holder.isBound() && holder.value() instanceof Item item && item != Items.AIR) {
                items.add(new ItemStack(item));
            }
            return;
        }
        if (value instanceof LockableIngredient ingredient) {
            if (ingredients.add(ingredient)) {
                ordered.add(ingredient);
            }
            return;
        }
        if (value instanceof Optional<?> optional) {
            optional.ifPresent(inner -> visit(inner, depth + 1));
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
            map.forEach((key, inner) -> {
                visit(key, depth + 1);
                visit(inner, depth + 1);
            });
        } else if (value instanceof Collection<?> collection) {
            for (Object inner : collection) {
                visit(inner, depth + 1);
            }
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
