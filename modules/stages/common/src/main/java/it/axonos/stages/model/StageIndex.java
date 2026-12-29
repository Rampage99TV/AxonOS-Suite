package it.axonos.stages.model;

import it.axonos.stages.AxonStagesCommon;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;


public final class StageIndex {

    public static final StageIndex EMPTY = new StageIndex(List.of());

    private record Rule(StageDefinition stage, List<Selector> include, List<Selector> exclude) {

        boolean matches(Identifier id, Predicate<Identifier> inTag, @Nullable Identifier output,
                        @Nullable Identifier type, @Nullable String machineMod) {
            for (Selector selector : exclude) {
                if (selector.matches(id, inTag, output, type)) {
                    return false;
                }
            }
            for (Selector selector : include) {
                if (selector.matches(id, inTag, output, type) || selector.isMod(machineMod)) {
                    return true;
                }
            }
            return false;
        }

        boolean locksMachinesOf(String mod) {
            return include.stream().anyMatch(selector -> selector.isMod(mod));
        }
    }

    private final Map<String, StageDefinition> stages = new LinkedHashMap<>();
    private final Map<LockType, List<Rule>> rules = new EnumMap<>(LockType.class);
    private final Map<LockType, Map<Identifier, List<StageDefinition>>> cache = new EnumMap<>(LockType.class);
    private final Map<String, List<StageDefinition>> machines = new LinkedHashMap<>();
    private final Map<String, Map<Identifier, List<StageDefinition>>> machineCache = new ConcurrentHashMap<>();

    public StageIndex(Collection<StageDefinition> definitions) {
        for (LockType type : LockType.values()) {
            rules.put(type, new ArrayList<>());
            cache.put(type, new ConcurrentHashMap<>());
        }
        for (StageDefinition stage : definitions) {
            stages.put(stage.id, stage);
            for (LockType type : LockType.values()) {
                List<Selector> include = new ArrayList<>();
                List<Selector> exclude = new ArrayList<>();
                for (String raw : stage.locks.of(type)) {
                    Selector selector = Selector.parse(raw);
                    if (selector == null) {
                        AxonStagesCommon.LOGGER.warn("Stage {}: ignoring invalid {} entry '{}'", stage.id, type, raw);
                    } else {
                        (selector.negated() ? exclude : include).add(selector);
                    }
                }
                if (!include.isEmpty()) {
                    rules.get(type).add(new Rule(stage, include, exclude));
                }
            }
        }
        for (Rule rule : rules.get(LockType.RECIPES)) {
            for (Selector selector : rule.include()) {
                if (selector.kind() == Selector.Kind.MOD && !selector.value().equals(Identifier.DEFAULT_NAMESPACE)) {
                    machines.computeIfAbsent(selector.value(), mod -> rules.get(LockType.RECIPES).stream()
                        .filter(other -> other.locksMachinesOf(mod)).map(Rule::stage).toList());
                }
            }
        }
    }

    public Collection<StageDefinition> stages() {
        return stages.values();
    }

    @Nullable
    public StageDefinition stage(String id) {
        return stages.get(id);
    }

    public boolean hasRules(LockType type) {
        return !rules.get(type).isEmpty();
    }

    public void clearCache() {
        cache.values().forEach(Map::clear);
        machineCache.clear();
    }

    List<StageDefinition> find(LockType type, Identifier id, Predicate<Identifier> inTag, @Nullable Identifier output) {
        return find(type, id, inTag, output, null, null);
    }

    List<StageDefinition> find(LockType type, Identifier id, Predicate<Identifier> inTag, @Nullable Identifier output,
                               @Nullable Identifier recipeType, @Nullable String machineMod) {
        List<StageDefinition> result = new ArrayList<>();
        for (Rule rule : rules.get(type)) {
            if (rule.matches(id, inTag, output, recipeType, machineMod)) {
                result.add(rule.stage());
            }
        }
        return List.copyOf(result);
    }

    public List<StageDefinition> item(ItemStack stack) {
        if (stack.isEmpty() || !hasRules(LockType.ITEMS)) {
            return List.of();
        }
        return cache.get(LockType.ITEMS).computeIfAbsent(BuiltInRegistries.ITEM.getKey(stack.getItem()),
            id -> find(LockType.ITEMS, id, tag -> itemInTag(stack.getItem(), tag), null));
    }

    public List<StageDefinition> block(Block block) {
        if (!hasRules(LockType.BLOCKS)) {
            return List.of();
        }
        return cache.get(LockType.BLOCKS).computeIfAbsent(BuiltInRegistries.BLOCK.getKey(block),
            id -> find(LockType.BLOCKS, id, tag -> block.defaultBlockState().is(TagKey.create(Registries.BLOCK, tag)), null));
    }

    public List<StageDefinition> dimension(Identifier dimension) {
        if (!hasRules(LockType.DIMENSIONS)) {
            return List.of();
        }
        return cache.get(LockType.DIMENSIONS).computeIfAbsent(dimension, id -> find(LockType.DIMENSIONS, id, tag -> false, null));
    }

    public List<StageDefinition> recipe(RecipeHolder<?> recipe, HolderLookup.Provider registries) {
        if (!hasRules(LockType.RECIPES)) {
            return List.of();
        }
        return cache.get(LockType.RECIPES).computeIfAbsent(recipe.id().identifier(), id -> findRecipe(recipe, id, registries, null));
    }

    public List<StageDefinition> recipe(RecipeHolder<?> recipe, HolderLookup.Provider registries, String machineMod) {
        if (!machines.containsKey(machineMod)) {
            return recipe(recipe, registries);
        }
        return machineCache.computeIfAbsent(machineMod, mod -> new ConcurrentHashMap<>())
            .computeIfAbsent(recipe.id().identifier(), id -> findRecipe(recipe, id, registries, machineMod));
    }

    private List<StageDefinition> findRecipe(RecipeHolder<?> recipe, Identifier id, HolderLookup.Provider registries, @Nullable String machineMod) {
        ItemStack output = resultOf(recipe, registries);
        return find(LockType.RECIPES, id, tag -> !output.isEmpty() && itemInTag(output.getItem(), tag),
            output.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(output.getItem()),
            BuiltInRegistries.RECIPE_TYPE.getKey(recipe.value().getType()), machineMod);
    }

    public Map<String, List<StageDefinition>> lockedMachines() {
        return machines;
    }

    public boolean hasRecipeExceptions() {
        return rules.get(LockType.RECIPES).stream().anyMatch(rule -> !rule.exclude().isEmpty());
    }

    public static ItemStack resultOf(RecipeHolder<?> recipe, HolderLookup.Provider registries) {
        if (recipe.value() instanceof SmithingTrimRecipe) {
            return ItemStack.EMPTY;
        }
        try {
            ContextMap context = new ContextMap.Builder().withParameter(SlotDisplayContext.REGISTRIES, registries).create(SlotDisplayContext.CONTEXT);
            for (RecipeDisplay display : recipe.value().display()) {
                ItemStack stack = display.result().resolveForFirstStack(context);
                if (!stack.isEmpty()) {
                    return stack;
                }
            }
        } catch (RuntimeException e) {
            return RecipeParts.of(recipe.value()).firstStack();
        }
        return RecipeParts.of(recipe.value()).firstStack();
    }

    public static boolean itemInTag(Item item, Identifier tag) {
        return new ItemStack(item).is(TagKey.create(Registries.ITEM, tag));
    }
}
