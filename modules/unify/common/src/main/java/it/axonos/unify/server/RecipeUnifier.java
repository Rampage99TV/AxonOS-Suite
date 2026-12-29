package it.axonos.unify.server;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import it.axonos.unify.AxonUnifyCommon;
import it.axonos.unify.model.MaterialGroup;
import it.axonos.unify.model.MaterialGroups;
import it.axonos.unify.model.RecipeRewriter;
import it.axonos.unify.model.RecipeSignature;
import it.axonos.unify.model.Unification;
import it.axonos.unify.model.UnifySettings;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;


public final class RecipeUnifier {

    private static final boolean STRING_INGREDIENTS = true;

    private static final ThreadLocal<HolderLookup.Provider> LOADING = new ThreadLocal<>();

    private static volatile List<MaterialGroup> groups = List.of();
    private static Map<Identifier, String> signatures = Map.of();
    private static Set<Identifier> conversions = Set.of();
    private static Map<Identifier, JsonObject> acceptedRecipes = Map.of();
    private static int materials;
    private static int changed;
    private static int removed;

    private RecipeUnifier() {
    }

    public static String summary() {
        return materials == 0 ? "Every material is back as it was"
            : materials + (materials == 1 ? " material, " : " materials, ") + changed + " recipes changed, " + removed + " duplicates removed";
    }

    public static void rememberTags(TagLoader.LoadResult<?> loaded) {
        if (!loaded.key().equals(Registries.ITEM)) {
            return;
        }
        Map<String, List<String>> tags = new HashMap<>();
        loaded.tags().forEach((tag, items) -> tags.put(tag.location().toString(),
            items.stream().flatMap(item -> item.unwrapKey().stream()).map(key -> key.identifier().toString()).toList()));
        groups = MaterialGroups.find(tags);
    }

    public static void begin(HolderLookup.Provider registries) {
        LOADING.set(registries);
    }

    public static void end() {
        LOADING.remove();
    }

    public static Map<Identifier, Resource> applyToFiles(FileToIdConverter lister, Map<Identifier, Resource> files) {
        HolderLookup.Provider registries = LOADING.get();
        if (registries == null) {
            return files;
        }
        signatures = Map.of();
        conversions = Set.of();
        acceptedRecipes = Map.of();
        materials = 0;
        changed = 0;
        removed = 0;
        try {
            UnifySettings settings = UnifyStorage.load();
            Unification unification = settings.choices.isEmpty() ? Unification.NONE : new Unification(groups, settings.choices);
            ServerUnify.activate(settings, unification);
            if (unification.isEmpty()) {
                return files;
            }
            materials = unification.size();
            Map<Identifier, JsonElement> recipes = new HashMap<>();
            files.forEach((file, resource) -> read(resource).ifPresent(json -> recipes.put(lister.fileToId(file), json)));
            Map<Identifier, Resource> result = new HashMap<>(files);
            rewrite(recipes, unification, registries.createSerializationContext(JsonOps.INSTANCE)).forEach((id, json) -> {
                if (json != recipes.get(id)) {
                    Resource original = files.get(lister.idToFile(id));
                    byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);
                    result.put(lister.idToFile(id), new Resource(original.source(), () -> new ByteArrayInputStream(bytes), original::metadata));
                }
            });
            return result;
        } catch (RuntimeException e) {
            AxonUnifyCommon.LOGGER.error("AxonOS Unify could not unify the recipes; loading them as they are", e);
            signatures = Map.of();
            conversions = Set.of();
            acceptedRecipes = Map.of();
            return files;
        }
    }

    private static Optional<JsonElement> read(Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            return Optional.of(JsonParser.parseReader(reader));
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }

    private static Map<Identifier, JsonElement> rewrite(Map<Identifier, JsonElement> recipes, Unification unification,
                                                              DynamicOps<JsonElement> ops) {
        Map<Identifier, JsonElement> result = new HashMap<>(recipes);
        Map<Identifier, String> newSignatures = new HashMap<>();
        Set<Identifier> newConversions = new HashSet<>();
        Map<Identifier, JsonObject> newAccepted = new HashMap<>();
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
            newAccepted.put(id, accepted);
            if (RecipeSignature.isNoop(accepted, unification)) {
                newConversions.add(id);
            }
        });
        signatures = newSignatures;
        conversions = newConversions;
        acceptedRecipes = newAccepted;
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

    public static Set<Identifier> redundant(Collection<RecipeHolder<?>> loaded, HolderLookup.Provider registries) {
        DynamicOps<JsonElement> ops = registries.createSerializationContext(JsonOps.INSTANCE);
        Set<Identifier> redundant = new HashSet<>();
        Map<String, List<RecipeHolder<?>>> bySignature = new HashMap<>();
        for (RecipeHolder<?> holder : loaded) {
            Identifier id = holder.id().identifier();
            if (conversions.contains(id)) {
                if (isUnchanged(holder, ops)) {
                    redundant.add(id);
                }
            } else if (signatures.containsKey(id)) {
                bySignature.computeIfAbsent(signatures.get(id), signature -> new ArrayList<>()).add(holder);
            }
        }
        for (List<RecipeHolder<?>> same : bySignature.values()) {
            if (same.size() < 2) {
                continue;
            }
            same.stream().filter(holder -> isUnchanged(holder, ops)).map(holder -> holder.id().identifier())
                .sorted(Comparator.comparing((Identifier id) -> !id.getNamespace().equals("minecraft"))
                .thenComparing(Identifier::toString)).skip(1).forEach(redundant::add);
        }
        removed = redundant.size();
        signatures = Map.of();
        conversions = Set.of();
        acceptedRecipes = Map.of();
        if (materials > 0) {
            AxonUnifyCommon.LOGGER.info("AxonOS Unify: {}", summary());
        }
        return redundant;
    }

    private static boolean isUnchanged(RecipeHolder<?> loaded, DynamicOps<JsonElement> ops) {
        try {
            DynamicOps<JsonElement> builtIn = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY).createSerializationContext(JsonOps.INSTANCE);
            JsonElement now = Recipe.CODEC.encodeStart(builtIn, loaded.value()).getOrThrow();
            Recipe<?> unified = Recipe.CODEC.parse(ops, acceptedRecipes.get(loaded.id().identifier())).getOrThrow();
            return now.equals(Recipe.CODEC.encodeStart(builtIn, unified).getOrThrow());
        } catch (RuntimeException e) {
            return true;
        }
    }
}
