package it.axonos.unify.server;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import it.axonos.unify.AxonUnifyCommon;
import it.axonos.unify.model.MaterialGroup;
import it.axonos.unify.model.MaterialGroups;
import it.axonos.unify.model.RecipeRewriter;
import it.axonos.unify.model.RecipeSignature;
import it.axonos.unify.model.Unification;
import it.axonos.unify.model.UnifySettings;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


public final class RecipeUnifier {

    private static final boolean STRING_INGREDIENTS = false;

    private static Map<ResourceLocation, String> signatures = Map.of();
    private static Set<ResourceLocation> conversions = Set.of();
    private static int materials;
    private static int changed;
    private static int removed;

    private RecipeUnifier() {
    }

    public static String summary() {
        return materials == 0 ? "Every material is back as it was"
            : materials + (materials == 1 ? " material, " : " materials, ") + changed + " recipes changed, " + removed + " duplicates removed";
    }

    public static Map<ResourceLocation, JsonElement> apply(Map<ResourceLocation, JsonElement> recipes, ResourceManager resources,
                                                          HolderLookup.Provider registries) {
        signatures = Map.of();
        conversions = Set.of();
        materials = 0;
        changed = 0;
        removed = 0;
        try {
            UnifySettings settings = UnifyStorage.load();
            Unification unification = settings.choices.isEmpty() ? Unification.NONE : new Unification(loadGroups(resources), settings.choices);
            ServerUnify.activate(settings, unification);
            if (unification.isEmpty()) {
                return recipes;
            }
            materials = unification.size();
            return rewrite(recipes, unification, registries.createSerializationContext(JsonOps.INSTANCE));
        } catch (RuntimeException e) {
            AxonUnifyCommon.LOGGER.error("AxonOS Unify could not unify the recipes; loading them as they are", e);
            signatures = Map.of();
            conversions = Set.of();
            return recipes;
        }
    }

    private static List<MaterialGroup> loadGroups(ResourceManager resources) {
        TagLoader<Holder<Item>> loader = new TagLoader<>(BuiltInRegistries.ITEM::getHolder, Registries.tagsDirPath(Registries.ITEM));
        Map<String, List<String>> tags = new HashMap<>();
        loader.loadAndBuild(resources).forEach((id, items) -> tags.put(id.toString(),
            items.stream().map(item -> BuiltInRegistries.ITEM.getKey(item.value()).toString()).toList()));
        return MaterialGroups.find(tags);
    }

    private static Map<ResourceLocation, JsonElement> rewrite(Map<ResourceLocation, JsonElement> recipes, Unification unification,
                                                              DynamicOps<JsonElement> ops) {
        Map<ResourceLocation, JsonElement> result = new HashMap<>(recipes);
        Map<ResourceLocation, String> newSignatures = new HashMap<>();
        Set<ResourceLocation> newConversions = new HashSet<>();
        recipes.forEach((id, json) -> {
            if (!(json instanceof JsonObject recipe) || id.getPath().startsWith("_")) {
                return;
            }
            RecipeRewriter.Result rewritten = RecipeRewriter.rewrite(recipe, unification, RecipeRewriter.Mode.INGREDIENTS_TO_TAGS, STRING_INGREDIENTS);
            if (!rewritten.touched()) {
                return;
            }
            JsonObject accepted = recipe;
            if (!rewritten.json().equals(recipe)) {
                accepted = firstThatLoads(recipe, rewritten.json(), unification, ops);
                if (accepted != recipe) {
                    changed++;
                    result.put(id, accepted);
                }
            }
            newSignatures.put(id, RecipeSignature.of(accepted));
            if (RecipeSignature.isNoop(accepted, unification)) {
                newConversions.add(id);
            }
        });
        signatures = newSignatures;
        conversions = newConversions;
        return result;
    }

    private static JsonObject firstThatLoads(JsonObject original, JsonObject rewritten, Unification unification, DynamicOps<JsonElement> ops) {
        if (loads(rewritten, ops)) {
            return rewritten;
        }
        JsonObject itemsOnly = RecipeRewriter.rewrite(original, unification, RecipeRewriter.Mode.ITEMS_ONLY, STRING_INGREDIENTS).json();
        return !itemsOnly.equals(original) && loads(itemsOnly, ops) ? itemsOnly : original;
    }

    private static boolean loads(JsonObject recipe, DynamicOps<JsonElement> ops) {
        try {
            return Recipe.CODEC.parse(ops, recipe).isSuccess();
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static Set<ResourceLocation> redundant(Collection<ResourceLocation> loaded) {
        Set<ResourceLocation> redundant = new HashSet<>();
        Map<String, List<ResourceLocation>> bySignature = new HashMap<>();
        for (ResourceLocation id : loaded) {
            if (conversions.contains(id)) {
                redundant.add(id);
            } else if (signatures.containsKey(id)) {
                bySignature.computeIfAbsent(signatures.get(id), signature -> new ArrayList<>()).add(id);
            }
        }
        for (List<ResourceLocation> same : bySignature.values()) {
            same.stream().sorted(Comparator.comparing((ResourceLocation id) -> !id.getNamespace().equals("minecraft"))
                .thenComparing(ResourceLocation::toString)).skip(1).forEach(redundant::add);
        }
        removed = redundant.size();
        signatures = Map.of();
        conversions = Set.of();
        if (materials > 0) {
            AxonUnifyCommon.LOGGER.info("AxonOS Unify: {}", summary());
        }
        return redundant;
    }
}
