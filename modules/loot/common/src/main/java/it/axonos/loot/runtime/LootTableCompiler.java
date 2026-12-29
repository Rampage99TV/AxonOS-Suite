package it.axonos.loot.runtime;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.axonos.core.util.AxonRegistryHelper;
import it.axonos.loot.AxonLootCommon;
import it.axonos.loot.model.LootEntryDefinition;
import it.axonos.loot.model.LootPoolDefinition;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.UniformContainerBase;
import net.minecraft.world.level.storage.loot.entries.TagEntry;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemKilledByPlayerCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProvider;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

 
public final class LootTableCompiler {

    private LootTableCompiler() {
    }

     
    public static Holder<ContextIntProvider> range(int min, int max) {
        return min == max ? ContextIntProviders.exactly(min) : ContextIntProviders.between(min, max);
    }

     
    public static Holder<ContextFloatProvider> range(float min, float max) {
        return min == max ? ContextFloatProviders.exactly(min) : ContextFloatProviders.between(min, max);
    }

     
    public static LootPool compilePool(LootPoolDefinition pool, HolderGetter.Provider registries) {
        LootPool.Builder builder = LootPool.lootPool()
            .setRolls(range(Math.max(0, pool.rollsMin), Math.max(pool.rollsMin, pool.rollsMax)))
            .setBonusRolls(ContextFloatProviders.exactly(Math.max(0, pool.bonusRolls)));
        for (LootEntryDefinition entry : pool.entries()) {
            UniformContainerBase.Builder<?> compiled = compileEntry(entry, registries);
            if (compiled != null) {
                builder.add(compiled);
            }
        }
        return builder.build();
    }

    @Nullable
    private static UniformContainerBase.Builder<?> compileEntry(LootEntryDefinition entry, HolderGetter.Provider registries) {
        Identifier id = AxonRegistryHelper.parseId(entry.cleanId());
        if (id == null) {
            AxonLootCommon.LOGGER.warn("Skipping loot entry with invalid id '{}'", entry.id);
            return null;
        }
        UniformContainerBase.Builder<?> builder;
        if (entry.isTag()) {
             
            Optional<HolderSet.Named<Item>> tag = registries.lookupOrThrow(Registries.ITEM).get(TagKey.create(Registries.ITEM, id));
            if (tag.isEmpty()) {
                AxonLootCommon.LOGGER.warn("Skipping loot entry for unknown item tag '#{}'", id);
                return null;
            }
            builder = TagEntry.tagContents(tag.get());
        } else {
            Optional<Item> item = AxonRegistryHelper.item(id);
            if (item.isEmpty()) {
                AxonLootCommon.LOGGER.warn("Skipping loot entry for unknown item '{}'", id);
                return null;
            }
            builder = LootItem.lootTableItem(item.get());
        }
        builder.setWeight(Math.max(1, entry.weight));
        int countMin = Math.max(0, entry.countMin);
        int countMax = Math.max(countMin, entry.countMax);
        if (countMin != 1 || countMax != 1) {
            builder.apply(SetItemCountFunction.setCount(range(countMin, countMax)));
        }
        if (entry.lootingBonus > 0) {
            builder.apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries.lookupOrThrow(Registries.ENCHANTMENT),
                ContextFloatProviders.between(0, entry.lootingBonus)));
        }
        if (entry.chance < 1.0F) {
            builder.when(LootItemRandomChanceCondition.randomChance(Math.max(0, entry.chance)));
        }
        if (entry.killedByPlayerOnly) {
            builder.when(LootItemKilledByPlayerCondition.killedByPlayer());
        }
        return builder;
    }

     
    public static JsonElement compilePoolJson(LootPoolDefinition pool, HolderGetter.Provider registries) {
        RegistryOps<JsonElement> ops = LootJson.encodeOps(registries);
        JsonElement json = LootPool.CODEC.encodeStart(ops, compilePool(pool, registries)).getOrThrow();
        if (json instanceof JsonObject object && pool.name != null && !pool.name.isBlank()) {
            object.addProperty("name", pool.name);
        }
        return json;
    }
}
