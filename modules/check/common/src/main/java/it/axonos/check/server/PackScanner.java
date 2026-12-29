package it.axonos.check.server;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.axonos.check.AxonCheckCommon;
import it.axonos.check.analysis.ClashFinder;
import it.axonos.check.analysis.EditScanner;
import it.axonos.check.analysis.Finding;
import it.axonos.check.analysis.ObtainGraph;
import it.axonos.check.analysis.RecipeFacts;
import it.axonos.core.config.AxonConfigManager;
import it.axonos.core.util.AxonRegistryHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;


final class PackScanner {

    private static final int MAX_MISSING = 4;

    private final MinecraftServer server;
    private final Collection<RecipeHolder<?>> recipes;
    private final Set<String> ignored;

    PackScanner(MinecraftServer server, Set<String> ignored) {
        this.ignored = ignored;
        this.server = server;
        this.recipes = List.copyOf(server.getRecipeManager().getRecipes());
    }

    List<Finding> scan() {
        Map<Path, JsonObject> customRecipes = folder(EditScanner.RECIPES, "custom");
        Set<String> customIds = new HashSet<>();
        customRecipes.values().forEach(json -> customIds.add(json.has("id") ? json.get("id").getAsString() : ""));
        PackIndex index = new PackIndex(server, customIds);
        List<RecipeFacts> facts = new ArrayList<>();
        RecipeReader reader = new RecipeReader(server.registryAccess());
        for (RecipeHolder<?> recipe : recipes) {
            try {
                RecipeFacts read = reader.read(recipe);
                if (read != null) {
                    facts.add(read);
                }
            } catch (RuntimeException | LinkageError e) {
                AxonCheckCommon.LOGGER.debug("Skipping recipe {}: {}", recipe.id(), e.toString());
            }
        }
        List<Finding> result = new ArrayList<>(unobtainable(index, facts));
        result.addAll(ClashFinder.find(facts));
        result.addAll(brokenEdits(index, customRecipes));
        return result;
    }

    private List<Finding> unobtainable(PackIndex index, List<RecipeFacts> facts) {
        ObtainGraph graph = new ObtainGraph();
        WorldSources world = new WorldSources(server, graph, index);
        world.collect();
        for (RecipeFacts recipe : facts) {
            graph.rule(recipe.filledSlots(), recipe.outputs());
        }
        recipes.stream().filter(recipe -> recipe.value() instanceof CustomRecipe).map(recipe -> recipe.id().getNamespace()).distinct()
            .filter(namespace -> !namespace.equals("minecraft")).forEach(world::dyeable);
        Set<String> removed = removedItems();
        removed.forEach(graph::forbid);
        FeatureFlagSet features = server.getWorldData().enabledFeatures();
        List<String> ids = AxonRegistryHelper.allItems().filter(item -> !(item instanceof SpawnEggItem) && item.isEnabled(features))
            .map(item -> AxonRegistryHelper.itemId(item).toString())
            .filter(id -> !removed.contains(id) && !world.isCreativeOnly(id)).toList();
        graph.solve(Set.of());
        Set<String> assumed = new HashSet<>();
        for (String id : ids) {
            if (!graph.isObtained(id) && explain(graph, id).isIgnored(ignored)) {
                assumed.add(id);
            }
        }
        List<Finding> result = new ArrayList<>();
        assumed.forEach(id -> result.add(explain(graph, id)));
        graph.solve(assumed);
        ids.stream().filter(id -> !graph.isObtained(id)).forEach(id -> result.add(explain(graph, id)));
        result.sort(Comparator.comparingInt((Finding finding) -> -finding.blocked()).thenComparing(Finding::subject));
        return result;
    }

    private static Finding explain(ObtainGraph graph, String id) {
        int blocked = graph.unlockedBy(id);
        List<Set<String>> missing = graph.missingFor(id, Set.of(id, ObtainGraph.BLOCK + id));
        if (missing.isEmpty()) {
            return Finding.unobtainable(id, Finding.Reason.NO_SOURCE, List.of(), blocked);
        }
        if (missing.stream().anyMatch(options -> options.contains(PackIndex.NOTHING))) {
            return Finding.unobtainable(id, Finding.Reason.EMPTY_INGREDIENT, List.of(), blocked);
        }
        List<String> names = missing.stream().map(options -> options.stream().sorted().findFirst().orElse(""))
            .map(option -> option.startsWith(ObtainGraph.BLOCK) ? option.substring(ObtainGraph.BLOCK.length()) : option)
            .distinct().limit(MAX_MISSING).toList();
        return Finding.unobtainable(id, Finding.Reason.MISSING_INGREDIENT, names, blocked);
    }

    private static Set<String> removedItems() {
        Set<String> removed = new HashSet<>();
        file(EditScanner.ITEMS, "disabled.json").filter(JsonElement::isJsonObject).ifPresent(json -> {
            Set<String> kept = new HashSet<>();
            if (json.getAsJsonObject().has("disabled")) {
                for (JsonElement entry : json.getAsJsonObject().getAsJsonArray("disabled")) {
                    String text = entry.getAsString().trim();
                    boolean negated = text.startsWith("!");
                    (negated ? kept : removed).addAll(select(negated ? text.substring(1).trim() : text));
                }
            }
            removed.removeAll(kept);
        });
        file(EditScanner.UNIFY, "unify.json").filter(JsonElement::isJsonObject).ifPresent(json -> {
            if (json.getAsJsonObject().get("choices") instanceof JsonObject choices) {
                for (Map.Entry<String, JsonElement> choice : choices.entrySet()) {
                    Set<String> items = PackIndex.tagItems(choice.getKey());
                    if (choice.getValue().isJsonPrimitive() && items.remove(choice.getValue().getAsString())) {
                        removed.addAll(items);
                    }
                }
            }
        });
        return removed;
    }

    private static Set<String> select(String selector) {
        if (selector.startsWith("#")) {
            return PackIndex.tagItems(selector.substring(1));
        }
        if (selector.startsWith("@")) {
            Set<String> result = new HashSet<>();
            AxonRegistryHelper.allItems().map(AxonRegistryHelper::itemId).filter(id -> id.getNamespace().equals(selector.substring(1)))
                .forEach(id -> result.add(id.toString()));
            return result;
        }
        return Set.of(selector);
    }

    private List<Finding> brokenEdits(PackIndex index, Map<Path, JsonObject> customRecipes) {
        EditScanner scanner = new EditScanner(index);
        JsonElement disabled = file(EditScanner.RECIPES, "disabled.json").orElse(null);
        Set<String> disabledIds = new HashSet<>();
        if (disabled != null && disabled.isJsonArray()) {
            disabled.getAsJsonArray().forEach(id -> disabledIds.add(id.getAsString()));
        }
        guard(() -> customRecipes.forEach((path, json) -> scanner.customRecipe(json, disabledIds.contains(json.get("id").getAsString()))));
        guard(() -> scanner.disabledRecipes(disabled));
        guard(() -> folder(EditScanner.LOOT, "modifiers").values().forEach(scanner::lootEdit));
        guard(() -> folder(EditScanner.LOOT, "overrides").values().forEach(scanner::lootEdit));
        guard(() -> scanner.disabledLoot(file(EditScanner.LOOT, "disabled.json").orElse(null)));
        Map<String, JsonObject> stages = new LinkedHashMap<>();
        folder(EditScanner.STAGES, "").forEach((path, json) -> stages.put(path.getFileName().toString().replaceAll("\\.json$", ""), json));
        guard(() -> stages.forEach((id, json) -> scanner.stage(id, json, stages.keySet())));
        guard(() -> scanner.disabledItems(file(EditScanner.ITEMS, "disabled.json").orElse(null)));
        guard(() -> scanner.unify(file(EditScanner.UNIFY, "unify.json").orElse(null)));
        return scanner.findings();
    }

    private static void guard(Runnable check) {
        try {
            check.run();
        } catch (RuntimeException e) {
            AxonCheckCommon.LOGGER.warn("Skipping some AxonOS edits: {}", e.toString());
        }
    }

    private static java.util.Optional<JsonElement> file(String module, String name) {
        return AxonConfigManager.readJson(AxonConfigManager.moduleDir(module).resolve(name));
    }

    private static Map<Path, JsonObject> folder(String module, String name) {
        Map<Path, JsonObject> result = new TreeMap<>();
        Path folder = AxonConfigManager.moduleDir(module).resolve(name);
        if (Files.isDirectory(folder)) {
            try (Stream<Path> files = Files.list(folder)) {
                files.filter(file -> file.getFileName().toString().endsWith(".json")).forEach(file ->
                    AxonConfigManager.readJson(file).filter(JsonElement::isJsonObject).ifPresent(json -> result.put(file, json.getAsJsonObject())));
            } catch (IOException e) {
                AxonCheckCommon.LOGGER.error("Cannot list {}", folder, e);
            }
        }
        return result;
    }
}
