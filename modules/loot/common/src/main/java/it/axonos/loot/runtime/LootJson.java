package it.axonos.loot.runtime;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.Optional;

 
public final class LootJson {

    private LootJson() {
    }

     
    public static RegistryOps<JsonElement> encodeOps(HolderGetter.Provider registries) {
        return RegistryOps.create(JsonOps.INSTANCE, new RegistryOps.RegistryInfoLookup() {
            @Override
            public <T> Optional<HolderGetter<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
                return registries.<T>lookup(key).map(AnyOwnerGetter::new);
            }
        });
    }

     
    public static RegistryOps<JsonElement> decodeOps(HolderGetter.Provider registries) {
        if (registries instanceof HolderLookup.Provider lookup) {
            return lookup.createSerializationContext(JsonOps.INSTANCE);
        }
        return RegistryOps.create(JsonOps.INSTANCE, new RegistryOps.RegistryInfoLookup() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> Optional<HolderGetter<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
                return (Optional<HolderGetter<T>>) registries.<T>lookup(key);
            }
        });
    }

    public static JsonElement encode(LootTable table, HolderGetter.Provider registries) {
        return LootTable.DIRECT_CODEC.encodeStart(encodeOps(registries), table).getOrThrow();
    }

    public static LootTable decode(JsonElement json, HolderGetter.Provider registries) {
        return LootTable.DIRECT_CODEC.parse(decodeOps(registries), json).getOrThrow();
    }

     
    private record AnyOwnerGetter<T>(HolderGetter<T> parent) implements HolderGetter<T> {

        @Override
        public Optional<Holder.Reference<T>> get(ResourceKey<T> id) {
            return parent.get(id);
        }

        @Override
        public Optional<HolderSet.Named<T>> get(TagKey<T> id) {
            return parent.get(id);
        }

        @Override
        public boolean canSerialize(HolderOwner<T> owner) {
            return true;
        }
    }
}
