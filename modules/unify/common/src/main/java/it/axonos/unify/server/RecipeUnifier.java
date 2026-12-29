package it.axonos.unify.server;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.axonos.unify.AxonUnifyCommon;
import it.axonos.unify.model.MaterialGroup;
import it.axonos.unify.model.MaterialGroups;
import it.axonos.unify.model.RecipeRewriter;
import it.axonos.unify.model.RecipeSignature;
import it.axonos.unify.model.Unification;
import it.axonos.unify.model.UnifySettings;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.item.crafting.Recipe;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;


public final class RecipeUnifier {

    private static final boolean STRING_INGREDIENTS = true;

    private static volatile List<MaterialGroup> groups = List.of();
    private static final Map<Identifier, String> SIGNATURES = new ConcurrentHashMap<>();
    private static final Set<Identifier> CONVERSIONS = ConcurrentHashMap.newKeySet();
    private static final Map<Identifier, Resource> EXPECTED = new ConcurrentHashMap<>();
    private static final Set<Identifier> CHANGED = ConcurrentHashMap.newKeySet();
    private static int materials;
    private static int removed;

    private RecipeUnifier() {
    }

    public static String summary() {
        return materials == 0 ? "Every material is back as it was"
            : materials + (materials == 1 ? " material, " : " materials, ") + CHANGED.size() + " recipes changed, " + removed + " duplicates removed";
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

    public static Map<Identifier, Resource> applyToFiles(FileToIdConverter lister, Map<Identifier, Resource> files) {
        reset();
        CHANGED.clear();
        materials = 0;
        removed = 0;
        try {
            UnifySettings settings = UnifyStorage.load();
            Unification unification = settings.choices.isEmpty() ? Unification.NONE : new Unification(groups, settings.choices);
            ServerUnify.activate(settings, unification);
            if (unification.isEmpty()) {
                return files;
            }
            materials = unification.size();
            Map<Identifier, Resource> result = new HashMap<>(files);
            files.forEach((file, resource) -> read(resource).ifPresent(json -> {
                Identifier id = lister.fileToId(file);
                Resource unified = rewrite(id, json, resource, unification);
                EXPECTED.put(id, unified);
                result.put(file, unified);
            }));
            return result;
        } catch (RuntimeException e) {
            AxonUnifyCommon.LOGGER.error("AxonOS Unify could not unify the recipes; loading them as they are", e);
            reset();
            return files;
        }
    }

    public static void loading(Identifier id, Resource resource) {
        if (SIGNATURES.containsKey(id) && EXPECTED.get(id) != resource) {
            SIGNATURES.remove(id);
            CONVERSIONS.remove(id);
            CHANGED.remove(id);
        }
    }

    private static void reset() {
        EXPECTED.clear();
        SIGNATURES.clear();
        CONVERSIONS.clear();
    }

    private static Optional<JsonElement> read(Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            return Optional.of(JsonParser.parseReader(reader));
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }

    private static Resource rewrite(Identifier id, JsonElement json, Resource original, Unification unification) {
        if (!(json instanceof JsonObject recipe) || id.getPath().startsWith("_")) {
            return original;
        }
        RecipeRewriter.Result rewritten = RecipeRewriter.rewrite(recipe, unification, RecipeRewriter.Mode.INGREDIENTS_TO_TAGS, STRING_INGREDIENTS);
        if (!rewritten.touched()) {
            return original;
        }
        accept(id, rewritten.json(), unification);
        if (rewritten.json().equals(recipe)) {
            return original;
        }
        CHANGED.add(id);
        Resource fallback = original;
        Runnable toOriginal = () -> {
            CHANGED.remove(id);
            EXPECTED.put(id, original);
            accept(id, recipe, unification);
        };
        Runnable onFallback = toOriginal;
        JsonObject itemsOnly = RecipeRewriter.rewrite(recipe, unification, RecipeRewriter.Mode.ITEMS_ONLY, STRING_INGREDIENTS).json();
        if (!itemsOnly.equals(recipe) && !itemsOnly.equals(rewritten.json())) {
            Resource itemsOnlyFile = new UnifiedRecipeResource(itemsOnly, original, original, toOriginal);
            fallback = itemsOnlyFile;
            onFallback = () -> {
                EXPECTED.put(id, itemsOnlyFile);
                accept(id, itemsOnly, unification);
            };
        }
        return new UnifiedRecipeResource(rewritten.json(), original, fallback, onFallback);
    }

    private static void accept(Identifier id, JsonObject recipe, Unification unification) {
        SIGNATURES.put(id, RecipeSignature.of(recipe));
        if (RecipeSignature.isNoop(recipe, unification)) {
            CONVERSIONS.add(id);
        } else {
            CONVERSIONS.remove(id);
        }
    }

    public static HolderLookup<Recipe<?>> withoutDuplicates(HolderLookup<Recipe<?>> recipes) {
        if (!(recipes instanceof HolderLookup.RegistryLookup<Recipe<?>> registry)) {
            return recipes;
        }
        Set<Identifier> redundant = redundant(registry.listElements().map(holder -> holder.key().identifier()).toList());
        if (redundant.isEmpty()) {
            return recipes;
        }
        return new HolderLookup.RegistryLookup.Delegate<>() {
            @Override
            public HolderLookup.RegistryLookup<Recipe<?>> parent() {
                return registry;
            }

            @Override
            public Stream<Holder.Reference<Recipe<?>>> listElements() {
                return registry.listElements().filter(holder -> !redundant.contains(holder.key().identifier()));
            }
        };
    }

    private static Set<Identifier> redundant(Collection<Identifier> loaded) {
        Set<Identifier> redundant = new HashSet<>();
        Map<String, List<Identifier>> bySignature = new HashMap<>();
        for (Identifier id : loaded) {
            if (CONVERSIONS.contains(id)) {
                redundant.add(id);
            } else if (SIGNATURES.containsKey(id)) {
                bySignature.computeIfAbsent(SIGNATURES.get(id), signature -> new ArrayList<>()).add(id);
            }
        }
        for (List<Identifier> same : bySignature.values()) {
            same.stream().sorted(Comparator.comparing((Identifier id) -> !id.getNamespace().equals("minecraft"))
                .thenComparing(Identifier::toString)).skip(1).forEach(redundant::add);
        }
        removed = redundant.size();
        reset();
        if (materials > 0) {
            AxonUnifyCommon.LOGGER.info("AxonOS Unify: {}", summary());
        }
        return redundant;
    }
}
