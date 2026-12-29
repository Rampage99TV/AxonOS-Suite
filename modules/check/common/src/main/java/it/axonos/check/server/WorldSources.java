package it.axonos.check.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.axonos.check.AxonCheckCommon;
import it.axonos.check.analysis.ObtainGraph;
import it.axonos.core.util.AxonRegistryHelper;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.storage.loot.LootTable;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.Collectors;


final class WorldSources {

    private static final String BLOCK = ObtainGraph.BLOCK;
    private static final Pattern CREATIVE_NAME = Pattern.compile("[^:]+:(creative_.*|.*_creative|debug_.*)");
    private static final Set<String> LOOT_KEYS = Set.of("name", "item", "id", "items");
    private static final String TRADES = "villager_trade";
    private static final String CONVERSIONS = "data_maps/block";
    private static final String BUILT_IN = "/axonos_check/sources.json";
    private static final List<String> WORLD_FOLDERS = List.of("worldgen/configured_feature", "worldgen/configured_carver", "worldgen/noise_settings",
        "worldgen/processor_list", "worldgen/structure", "worldgen/template_pool", "worldgen/feature", "worldgen/material_rule",
        "worldgen/block_state_provider");
    private static final String STRUCTURES = "structure";
    private static final String LOOT_MODIFIERS = "loot_modifiers";
    private static final String POWDER = "_powder";
    private static final String SERVED = "_block";
    private static final String STRIPPED = "stripped_";
    private static final String STRIPPED_SUFFIX = "_stripped";
    private static final String DEEPSLATE = "deepslate_";

    private final MinecraftServer server;
    private final ObtainGraph graph;
    private final PackIndex index;
    private final Set<String> creativeOnly = new HashSet<>();

    WorldSources(MinecraftServer server, ObtainGraph graph, PackIndex index) {
        this.server = server;
        this.graph = graph;
        this.index = index;
    }

    boolean isCreativeOnly(String id) {
        return creativeOnly.contains(id) || CREATIVE_NAME.matcher(id).matches();
    }

    void collect() {
        blocks();
        worldFolders();
        conversions();
        structures();
        loot();
        trades();
        builtIn();
    }

    private static String block(Block block) {
        return BLOCK + BuiltInRegistries.BLOCK.getKey(block);
    }

    private static String item(Item item) {
        return AxonRegistryHelper.itemId(item).toString();
    }

    private void convert(String from, String to) {
        graph.rule(List.of(Set.of(from)), Set.of(to));
    }

    private void blocks() {
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof BlockItem blockItem) {
                convert(item(item), block(blockItem.getBlock()));
            } else if (item instanceof BucketItem && item != Items.BUCKET) {
                convert(item(Items.BUCKET), item(item));
            }
        }
        for (Block block : BuiltInRegistries.BLOCK) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            Item own = block.asItem();
            if (block instanceof FlowerPotBlock pot) {
                graph.rule(List.of(Set.of(item(pot.getPotted().asItem())), Set.of(item(Items.FLOWER_POT))), Set.of(block(block)));
            } else if (own != Items.AIR) {
                convert(item(own), block(block));
            } else if (!(block instanceof CandleCakeBlock)) {
                graph.source(block(block));
            }
            String path = id.getPath();
            if (path.endsWith(SERVED)) {
                AxonRegistryHelper.item(id.withPath(path.substring(0, path.length() - SERVED.length())).toString())
                    .filter(food -> food.components().has(DataComponents.FOOD)).ifPresent(food -> convert(block(block), item(food)));
            }
            if (path.contains(STRIPPED)) {
                derive(id.withPath(path.replace(STRIPPED, "")), block);
            }
            if (path.endsWith(STRIPPED_SUFFIX)) {
                derive(id.withPath(path.replace(STRIPPED_SUFFIX, "")), block);
            }
            if (path.startsWith(DEEPSLATE) && path.endsWith("_ore")) {
                derive(id.withPath(path.substring(DEEPSLATE.length())), block);
            }
            Identifier hardened = id.withPath(path.replace(POWDER, ""));
            if (path.endsWith(POWDER) && BuiltInRegistries.BLOCK.containsKey(hardened)) {
                convert(block(block), item(BuiltInRegistries.BLOCK.getValue(hardened).asItem()));
            }
        }
        WeatheringCopper.NEXT_BY_BLOCK.get().forEach((from, to) -> convert(block(from), block(to)));
        HoneycombItem.WAXABLES.get().forEach((from, to) -> {
            convert(block(from), block(to));
            convert(block(to), block(from));
        });
    }

    private void derive(Identifier from, Block to) {
        if (BuiltInRegistries.BLOCK.containsKey(from)) {
            convert(BLOCK + from, block(to));
        }
    }

    private void worldFolders() {
        for (String folder : WORLD_FOLDERS) {
            forEachJson(folder, json -> strings(json, text -> {
                Identifier id = AxonRegistryHelper.parseId(text);
                if (id != null && BuiltInRegistries.BLOCK.containsKey(id)) {
                    graph.source(BLOCK + id);
                }
            }));
        }
        forEachJson(LOOT_MODIFIERS, json -> strings(json, text -> AxonRegistryHelper.item(text).ifPresent(item -> graph.source(item(item)))));
    }

    private void conversions() {
        server.getResourceManager().listResourceStacks(CONVERSIONS, path -> path.getPath().endsWith(".json")).forEach((id, files) ->
            files.forEach(file -> readJson(id, file, json -> {
                if (json.isJsonObject() && json.getAsJsonObject().get("values") instanceof JsonObject values) {
                    values.entrySet().forEach(entry -> strings(entry.getValue(), to -> convertBlocks(entry.getKey(), to)));
                }
            })));
    }

    private void convertBlocks(String from, String to) {
        if (index.hasBlock(from) && index.hasBlock(to)) {
            convert(BLOCK + from, BLOCK + to);
            convert(BLOCK + to, BLOCK + from);
        }
    }

    void dyeable(String namespace) {
        Map<String, Set<String>> families = new HashMap<>();
        for (Identifier id : BuiltInRegistries.ITEM.keySet()) {
            for (DyeColor color : id.getNamespace().equals(namespace) ? DyeColor.values() : new DyeColor[0]) {
                if (id.getPath().startsWith(color.getName() + "_")) {
                    families.computeIfAbsent(id.getPath().substring(color.getName().length()), key -> new TreeSet<>()).add(id.toString());
                }
            }
        }
        families.values().stream().filter(family -> family.size() == DyeColor.values().length)
            .forEach(family -> graph.rule(List.of(family), family));
    }

    private void forEachJson(String folder, Consumer<JsonElement> action) {
        server.getResourceManager().listResources(folder, path -> path.getPath().endsWith(".json"))
            .forEach((id, file) -> readJson(id, file, action));
    }

    private static void readJson(Identifier id, Resource file, Consumer<JsonElement> action) {
        try (BufferedReader reader = file.openAsReader()) {
            action.accept(JsonParser.parseReader(reader));
        } catch (IOException | RuntimeException e) {
            AxonCheckCommon.LOGGER.debug("Skipping {}: {}", id, e.toString());
        }
    }

    private static void strings(JsonElement json, Consumer<String> action) {
        if (json.isJsonObject()) {
            json.getAsJsonObject().entrySet().forEach(entry -> strings(entry.getValue(), action));
        } else if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(element -> strings(element, action));
        } else if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            action.accept(json.getAsString());
        }
    }

    private void structures() {
        for (Map.Entry<Identifier, Resource> file : server.getResourceManager()
            .listResources(STRUCTURES, path -> path.getPath().endsWith(".nbt")).entrySet()) {
            try (InputStream input = file.getValue().open()) {
                CollectFields fields = new CollectFields(new FieldSelector(ListTag.TYPE, "palette"), new FieldSelector(ListTag.TYPE, "palettes"));
                NbtIo.parseCompressed(input, fields, NbtAccounter.unlimitedHeap());
                palette(fields.getResult());
            } catch (IOException | RuntimeException e) {
                AxonCheckCommon.LOGGER.debug("Skipping structure {}: {}", file.getKey(), e.toString());
            }
        }
    }

    private void palette(Tag tag) {
        if (tag instanceof ListTag list) {
            list.forEach(this::palette);
        } else if (tag instanceof StringTag text) {
            graph.source(BLOCK + text.value());
        } else if (tag instanceof CompoundTag compound) {
            Optional<String> name = compound.getString("Name").or(() -> compound.getString("name"));
            if (name.isPresent()) {
                graph.source(BLOCK + name.get());
            } else {
                compound.keySet().forEach(key -> palette(compound.get(key)));
            }
        }
    }

    private void loot() {
        Map<String, Set<String>> owners = new HashMap<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            block.getLootTable().ifPresent(table ->
                owners.computeIfAbsent(table.identifier().toString(), key -> new TreeSet<>()).add(block(block)));
        }
        HolderLookup.Provider registries = server.reloadableRegistries().lookup();
        RegistryOps<JsonElement> ops = PlainOps.of(registries);
        for (String table : index.lootTables()) {
            Identifier id = Identifier.parse(table);
            LootTable loaded = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
            Set<String> items = new HashSet<>();
            try {
                lootItems(LootTable.DIRECT_CODEC.encodeStart(ops, loaded).getOrThrow(), items);
            } catch (RuntimeException e) {
                AxonCheckCommon.LOGGER.debug("Reading loot table {} from its file: {}", table, e.toString());
                lootFile(id, items);
            }
            Set<String> blocks = owners.get(table);
            graph.rule(blocks == null ? List.of() : List.of(blocks), items);
        }
    }

    private void lootFile(Identifier id, Set<String> into) {
        server.getResourceManager().getResource(id.withPath(Registries.elementsDirPath(Registries.LOOT_TABLE) + "/" + id.getPath() + ".json"))
            .ifPresent(resource -> {
                try (BufferedReader reader = resource.openAsReader()) {
                    lootItems(JsonParser.parseReader(reader), into);
                } catch (IOException | RuntimeException e) {
                    AxonCheckCommon.LOGGER.debug("Skipping loot table {}: {}", id, e.toString());
                }
            });
    }

    private static void lootItems(JsonElement json, Set<String> into) {
        if (json instanceof JsonArray array) {
            array.forEach(element -> lootItems(element, into));
        } else if (json instanceof JsonObject object) {
            boolean tag = object.has("type") && object.get("type").toString().endsWith("tag\"");
            object.entrySet().stream().filter(entry -> !entry.getKey().startsWith("condition")).forEach(entry -> {
                if (LOOT_KEYS.contains(entry.getKey())) {
                    strings(entry.getValue(), id -> lootItem(id, tag, into));
                }
                if (!entry.getValue().isJsonPrimitive()) {
                    lootItems(entry.getValue(), into);
                }
            });
        }
    }

    private static void lootItem(String id, boolean tag, Set<String> into) {
        if (tag || id.startsWith("#")) {
            into.addAll(PackIndex.tagItems(id.startsWith("#") ? id.substring(1) : id));
        } else {
            AxonRegistryHelper.item(id).ifPresent(item -> into.add(item(item)));
        }
    }

    private void trades() {
        Set<String> sold = new HashSet<>();
        forEachJson(TRADES, json -> {
            if (json.isJsonObject() && json.getAsJsonObject().has("gives")) {
                lootItems(json.getAsJsonObject().get("gives"), sold);
            }
        });
        sold.forEach(graph::source);
    }

    private void builtIn() {
        try (InputStream input = WorldSources.class.getResourceAsStream(BUILT_IN);
             Reader reader = new InputStreamReader(java.util.Objects.requireNonNull(input), StandardCharsets.UTF_8)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            json.getAsJsonArray("blocks").forEach(id -> expandBlocks(id.getAsString()).forEach(graph::source));
            json.getAsJsonArray("items").forEach(id -> expand(id.getAsString()).forEach(graph::source));
            json.getAsJsonArray("creative_only").forEach(id -> creativeOnly.addAll(expand(id.getAsString())));
            for (JsonElement element : json.getAsJsonArray("actions")) {
                JsonObject action = element.getAsJsonObject();
                List<Set<String>> needs = new ArrayList<>();
                action.getAsJsonArray("needs").forEach(id -> needs.add(expand(id.getAsString())));
                Set<String> gives = new HashSet<>();
                action.getAsJsonArray("gives").forEach(id -> gives.addAll(expand(id.getAsString())));
                graph.rule(needs, gives);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + BUILT_IN, e);
        }
    }

    private static Set<String> expandBlocks(String id) {
        Set<String> result = new HashSet<>();
        Set<String> blocks = id.startsWith("#") ? PackIndex.blocksIn(id.substring(1)) : Set.of(id);
        blocks.forEach(block -> result.add(BLOCK + block));
        return result;
    }

    private static Set<String> expand(String id) {
        if (id.startsWith(BLOCK)) {
            return expandBlocks(id.substring(BLOCK.length()));
        }
        if (id.endsWith("*")) {
            String prefix = id.substring(0, id.length() - 1);
            return AxonRegistryHelper.allItems().map(WorldSources::item).filter(other -> other.startsWith(prefix)).collect(Collectors.toSet());
        }
        return id.startsWith("#") ? PackIndex.tagItems(id.substring(1)) : Set.of(id);
    }
}
