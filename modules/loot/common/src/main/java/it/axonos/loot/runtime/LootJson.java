package it.axonos.loot.runtime;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.Optional;
import java.util.stream.Stream;

 
public final class LootJson {

    private LootJson() {
    }

     
    public static RegistryOps<JsonElement> encodeOps(HolderLookup.Provider registries) {
        HolderLookup.Provider unwrapped = new HolderLookup.Provider() {
            @Override
            public Stream<ResourceKey<? extends Registry<?>>> listRegistryKeys() {
                return registries.listRegistryKeys();
            }

            @Override
            public <T> Optional<HolderLookup.RegistryLookup<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
                return registries.<T>lookup(key).map(LootJson::unwrap);
            }
        };
        return unwrapped.createSerializationContext(JsonOps.INSTANCE);
    }

     
    public static RegistryOps<JsonElement> decodeOps(HolderLookup.Provider registries) {
        return registries.createSerializationContext(JsonOps.INSTANCE);
    }

    private static <T> HolderLookup.RegistryLookup<T> unwrap(HolderLookup.RegistryLookup<T> lookup) {
        HolderLookup.RegistryLookup<T> current = lookup;
        while (current instanceof HolderLookup.RegistryLookup.Delegate<T> delegate) {
            current = delegate.parent();
        }
        return current;
    }

    public static JsonElement encode(LootTable table, HolderLookup.Provider registries) {
        return LootTable.DIRECT_CODEC.encodeStart(encodeOps(registries), table).getOrThrow();
    }

    public static LootTable decode(JsonElement json, HolderLookup.Provider registries) {
        return LootTable.DIRECT_CODEC.parse(decodeOps(registries), json).getOrThrow();
    }
}
