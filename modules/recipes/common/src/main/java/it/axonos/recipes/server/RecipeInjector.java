package it.axonos.recipes.server;

import it.axonos.recipes.AxonRecipesCommon;
import it.axonos.recipes.data.CustomRecipeEntry;
import it.axonos.recipes.data.RecipeStorage;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

 
public final class RecipeInjector {

     
    private static final String RECIPE_DIR = Registries.elementsDirPath(Registries.RECIPE);

    private RecipeInjector() {
    }

     
    public static boolean isRecipeLister(FileToIdConverter lister) {
        return RECIPE_DIR.equals(lister.prefix()) && ".json".equals(lister.extension());
    }

     
    public static Map<Identifier, Resource> applyToResources(FileToIdConverter lister, Map<Identifier, Resource> resources) {
        if (resources.isEmpty()) {
            return resources;
        }
        Map<Identifier, Resource> result = new LinkedHashMap<>(resources);
        try {
             
            Resource fallback = resources.values().iterator().next();
            int added = 0;
            int overridden = 0;
            for (Map.Entry<Identifier, CustomRecipeEntry> custom : RecipeStorage.loadCustom().entrySet()) {
                Identifier file = lister.idToFile(custom.getKey());
                byte[] json = custom.getValue().toRecipeJson().toString().getBytes(StandardCharsets.UTF_8);
                Resource previous = result.get(file);
                Resource source = previous != null ? previous : fallback;
                result.put(file, new Resource(source.source(), () -> new ByteArrayInputStream(json)));
                if (previous == null) {
                    added++;
                } else {
                    overridden++;
                }
            }
            if (added + overridden > 0) {
                AxonRecipesCommon.LOGGER.info("AxonOS Recipes: {} custom recipes added, {} overridden", added, overridden);
            }
        } catch (RuntimeException e) {
             
            AxonRecipesCommon.LOGGER.error("AxonOS Recipes failed to apply its recipe config; loading datapack recipes only", e);
            return resources;
        }
        return result;
    }

     
    public static <T> Stream<Holder.Reference<T>> withoutDisabled(Stream<Holder.Reference<T>> recipes) {
        Set<Identifier> disabled;
        try {
            disabled = RecipeStorage.loadDisabled();
        } catch (RuntimeException e) {
            AxonRecipesCommon.LOGGER.error("AxonOS Recipes could not read its disabled recipes; keeping them all", e);
            return recipes;
        }
        if (disabled.isEmpty()) {
            return recipes;
        }
        List<Holder.Reference<T>> kept = new ArrayList<>();
        int removed = 0;
        for (Holder.Reference<T> recipe : (Iterable<Holder.Reference<T>>) recipes::iterator) {
            if (disabled.contains(recipe.key().identifier())) {
                removed++;
            } else {
                kept.add(recipe);
            }
        }
        if (removed > 0) {
            AxonRecipesCommon.LOGGER.info("AxonOS Recipes: {} recipes disabled", removed);
        }
        return kept.stream();
    }
}
