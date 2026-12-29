package it.axonos.check.server;

import it.axonos.check.analysis.PackContent;
import it.axonos.core.platform.ModInfo;
import it.axonos.core.platform.Services;
import it.axonos.core.util.AxonRegistryHelper;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Predicate;


final class PackIndex implements PackContent {

    static final String NOTHING = "#nothing";

    private final MinecraftServer server;
    private final Set<String> namespaces = new HashSet<>(Set.of("minecraft", "c", "neoforge", "forge", "fabric", "axonos"));
    private final Set<String> lootTables = new HashSet<>();
    private final Set<String> customRecipes;

    PackIndex(MinecraftServer server, Set<String> customRecipes) {
        this.server = server;
        this.customRecipes = customRecipes;
        for (ModInfo mod : Services.PLATFORM.getLoadedMods()) {
            namespaces.add(mod.modId());
        }
        BuiltInRegistries.ITEM.keySet().forEach(id -> namespaces.add(id.getNamespace()));
        BuiltInRegistries.BLOCK.keySet().forEach(id -> namespaces.add(id.getNamespace()));
        server.reloadableRegistries().lookup().lookupOrThrow(Registries.LOOT_TABLE).listElementIds()
            .forEach(key -> lootTables.add(key.identifier().toString()));
    }

    static Set<String> tagItems(String tag) {
        Set<String> result = new LinkedHashSet<>();
        Identifier id = AxonRegistryHelper.parseId(tag);
        if (id != null) {
            AxonRegistryHelper.tagItems(AxonRegistryHelper.itemTag(id)).forEach(item -> result.add(AxonRegistryHelper.itemId(item).toString()));
        }
        return result;
    }

    private static boolean test(String id, Predicate<Identifier> exists) {
        Identifier parsed = AxonRegistryHelper.parseId(id);
        return parsed != null && exists.test(parsed);
    }

    private static <T> boolean tagHasContent(Registry<T> registry, Identifier tag) {
        return registry.get(TagKey.create(registry.key(), tag)).map(set -> set.size() > 0).orElse(false);
    }

    Set<String> lootTables() {
        return lootTables;
    }

    @Override
    public boolean hasNamespace(String namespace) {
        return namespaces.contains(namespace);
    }

    @Override
    public boolean hasItem(String id) {
        return test(id, BuiltInRegistries.ITEM::containsKey);
    }

    @Override
    public boolean hasItemTag(String id) {
        return test(id, tag -> tagHasContent(BuiltInRegistries.ITEM, tag));
    }

    @Override
    public boolean hasBlock(String id) {
        return test(id, BuiltInRegistries.BLOCK::containsKey);
    }

    @Override
    public boolean hasBlockTag(String id) {
        return test(id, tag -> tagHasContent(BuiltInRegistries.BLOCK, tag));
    }

    @Override
    public boolean hasRegistered(String id) {
        return test(id, key -> BuiltInRegistries.REGISTRY.stream().anyMatch(registry -> registry.containsKey(key)));
    }

    @Override
    public boolean hasAnyTag(String id) {
        return test(id, tag -> BuiltInRegistries.REGISTRY.stream().anyMatch(registry -> tagHasContent(registry, tag)));
    }

    @Override
    public boolean isItemInTag(String item, String tag) {
        return tagItems(tag).contains(item);
    }

    @Override
    public boolean hasRecipe(String id) {
        return customRecipes.contains(id) || isRecipeLoaded(id) || test(id, key -> server.getResourceManager()
            .getResource(key.withPath(Registries.elementsDirPath(Registries.RECIPE) + "/" + key.getPath() + ".json")).isPresent());
    }

    @Override
    public boolean isRecipeLoaded(String id) {
        return test(id, key -> server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, key)).isPresent());
    }

    @Override
    public boolean hasRecipeType(String id) {
        return test(id, BuiltInRegistries.RECIPE_TYPE::containsKey);
    }

    @Override
    public boolean hasRecipeSerializer(String id) {
        return test(id, BuiltInRegistries.RECIPE_SERIALIZER::containsKey);
    }

    @Override
    public boolean hasLootTable(String id) {
        return lootTables.contains(id);
    }

    @Override
    public boolean hasDimension(String id) {
        return test(id, key -> server.levelKeys().contains(ResourceKey.create(Registries.DIMENSION, key)));
    }

    @Override
    public boolean hasAdvancement(String id) {
        return test(id, key -> server.getAdvancements().get(key) != null);
    }

    @Override
    public boolean hasEntity(String id) {
        return test(id, BuiltInRegistries.ENTITY_TYPE::containsKey);
    }

    @Override
    public boolean hasEntityTag(String id) {
        return test(id, tag -> tagHasContent(BuiltInRegistries.ENTITY_TYPE, tag));
    }

    static Set<String> blocksIn(String tag) {
        Set<String> result = new LinkedHashSet<>();
        Identifier id = AxonRegistryHelper.parseId(tag);
        if (id != null) {
            BuiltInRegistries.BLOCK.get(TagKey.create(Registries.BLOCK, id)).ifPresent(set -> set.forEach(holder -> {
                Block block = holder.value();
                result.add(BuiltInRegistries.BLOCK.getKey(block).toString());
            }));
        }
        return result;
    }
}
