package it.axonos.recipes.data;

import it.axonos.core.util.AxonRegistryHelper;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import it.axonos.core.config.AxonConfigManager;
import it.axonos.recipes.AxonRecipesCommon;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;


public final class RecipeStorage {

    public static final String MODULE = "recipes";
    public static final String CUSTOM_DIR = "custom";
    public static final String DISABLED_FILE = "disabled.json";

    private RecipeStorage() {
    }

    public static Path root() {
        return AxonConfigManager.moduleDir(MODULE);
    }

    public static Path customDir() {
        return root().resolve(CUSTOM_DIR);
    }

    public static Path disabledFile() {
        return root().resolve(DISABLED_FILE);
    }


    public static String displayPath(CustomRecipeEntry entry) {
        return "config/axonos/" + MODULE + "/" + CUSTOM_DIR + "/" + entry.fileName();
    }




    public static Map<ResourceLocation, CustomRecipeEntry> loadCustom() {
        Map<ResourceLocation, CustomRecipeEntry> entries = new LinkedHashMap<>();
        for (Path file : customFiles()) {
            readEntry(file).ifPresent(entry -> {
                ResourceLocation id = entry.parsedId();
                if (entries.put(id, entry) != null) {
                    AxonRecipesCommon.LOGGER.warn("Duplicate custom recipe id {} in {}: the last file wins", id, file);
                }
            });
        }
        return entries;
    }

    private static List<Path> customFiles() {
        Path dir = customDir();
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(p -> p.getFileName().toString().endsWith(".json")).sorted().toList();
        } catch (IOException e) {
            AxonRecipesCommon.LOGGER.error("Cannot list {}", dir, e);
            return List.of();
        }
    }

    private static Optional<CustomRecipeEntry> readEntry(Path file) {
        return AxonConfigManager.readJson(file).flatMap(json -> {
            try {
                CustomRecipeEntry entry = CustomRecipeEntry.fromJson(json);
                List<String> errors = entry.validate();
                if (!errors.isEmpty()) {
                    AxonRecipesCommon.LOGGER.error("Skipping invalid custom recipe {}: {}", file, String.join("; ", errors));
                    return Optional.empty();
                }
                return Optional.of(entry);
            } catch (RuntimeException e) {
                AxonRecipesCommon.LOGGER.error("Skipping malformed custom recipe {}: {}", file, e.getMessage());
                return Optional.empty();
            }
        });
    }


    public static Path save(CustomRecipeEntry entry) throws IOException {
        Path target = customDir().resolve(entry.fileName());
        deleteFilesFor(entry.parsedId(), target);
        AxonConfigManager.writeJson(target, entry.toJson());
        return target;
    }


    public static boolean delete(ResourceLocation id) throws IOException {
        return deleteFilesFor(id, null);
    }

    private static boolean deleteFilesFor(ResourceLocation id, Path keep) throws IOException {
        boolean deleted = false;
        for (Path file : customFiles()) {
            if (file.equals(keep)) {
                continue;
            }
            Optional<CustomRecipeEntry> entry = readEntry(file);
            if (entry.isPresent() && id.equals(entry.get().parsedId())) {
                Files.deleteIfExists(file);
                deleted = true;
            }
        }
        return deleted;
    }




    public static Set<ResourceLocation> loadDisabled() {
        Set<ResourceLocation> ids = new TreeSet<>();
        Optional<JsonElement> json = AxonConfigManager.readJson(disabledFile());
        if (json.isEmpty()) {
            return ids;
        }
        if (!json.get().isJsonArray()) {
            AxonRecipesCommon.LOGGER.error("{} must be a JSON array of recipe ids", disabledFile());
            return ids;
        }
        for (JsonElement element : json.get().getAsJsonArray()) {
            ResourceLocation id = element.isJsonPrimitive() ? AxonRegistryHelper.parseId(element.getAsString()) : null;
            if (id == null) {
                AxonRecipesCommon.LOGGER.warn("Ignoring invalid id {} in {}", element, disabledFile());
            } else {
                ids.add(id);
            }
        }
        return ids;
    }


    public static void saveDisabled(Set<ResourceLocation> ids) throws IOException {
        JsonArray array = new JsonArray();
        new TreeSet<>(ids).forEach(id -> array.add(id.toString()));
        AxonConfigManager.writeJson(disabledFile(), array);
    }
}
