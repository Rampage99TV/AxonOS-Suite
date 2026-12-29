package it.axonos.recipes.server;

import java.util.stream.Stream;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Holder;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayInputStream;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.PackResources;
import net.minecraft.resources.FileToIdConverter;
import com.google.gson.JsonElement;
import it.axonos.recipes.AxonRecipesCommon;
import it.axonos.recipes.data.CustomRecipeEntry;
import it.axonos.recipes.data.RecipeStorage;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

 
public final class RecipeInjector {

    private RecipeInjector() {
    }

     
    public static Map<Identifier, JsonElement> apply(Map<Identifier, JsonElement> recipes) {
        Map<Identifier, JsonElement> result = new HashMap<>(recipes);
        try {
            int added = 0;
            int overridden = 0;
            for (Map.Entry<Identifier, CustomRecipeEntry> custom : RecipeStorage.loadCustom().entrySet()) {
                if (result.put(custom.getKey(), custom.getValue().toRecipeJson()) == null) {
                    added++;
                } else {
                    overridden++;
                }
            }
            Set<Identifier> disabled = RecipeStorage.loadDisabled();
            int removed = 0;
            for (Identifier id : disabled) {
                if (result.remove(id) != null) {
                    removed++;
                }
            }
            if (added + overridden + removed > 0) {
                AxonRecipesCommon.LOGGER.info("AxonOS Recipes: {} custom recipes added, {} overridden, {} disabled",
                    added, overridden, removed);
            }
        } catch (RuntimeException e) {
             
            AxonRecipesCommon.LOGGER.error("AxonOS Recipes failed to apply its recipe config; loading datapack recipes only", e);
            return recipes;
        }
        return result;
    }

     
    public static Map<Identifier, Resource> applyToFiles(FileToIdConverter lister, Map<Identifier, Resource> files) {
        if (files.isEmpty()) {
            return files;
        }
        Map<Identifier, Resource> result = new HashMap<>(files);
        try {
            PackResources anySource = files.values().iterator().next().source();
            int added = 0;
            int overridden = 0;
            for (Map.Entry<Identifier, CustomRecipeEntry> custom : RecipeStorage.loadCustom().entrySet()) {
                Identifier file = lister.idToFile(custom.getKey());
                byte[] json = custom.getValue().toRecipeJson().toString().getBytes(StandardCharsets.UTF_8);
                Resource previous = result.get(file);
                PackResources source = previous != null ? previous.source() : anySource;
                result.put(file, new CustomRecipeResource(source, () -> new ByteArrayInputStream(json), previous));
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
            return files;
        }
        return result;
    }

     
    public static HolderLookup<Recipe<?>> withoutDisabled(HolderLookup<Recipe<?>> recipes) {
        Set<Identifier> disabled;
        try {
            disabled = RecipeStorage.loadDisabled();
        } catch (RuntimeException e) {
            AxonRecipesCommon.LOGGER.error("AxonOS Recipes failed to read its disabled recipes", e);
            return recipes;
        }
        if (disabled.isEmpty() || !(recipes instanceof HolderLookup.RegistryLookup<Recipe<?>> registry)) {
            return recipes;
        }
        long removed = registry.listElements().filter(holder -> disabled.contains(holder.key().identifier())).count();
        if (removed > 0) {
            AxonRecipesCommon.LOGGER.info("AxonOS Recipes: {} recipes disabled", removed);
        }
        return new HolderLookup.RegistryLookup.Delegate<>() {
            @Override
            public HolderLookup.RegistryLookup<Recipe<?>> parent() {
                return registry;
            }

            @Override
            public Stream<Holder.Reference<Recipe<?>>> listElements() {
                return registry.listElements().filter(holder -> !disabled.contains(holder.key().identifier()));
            }
        };
    }
}
