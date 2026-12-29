package it.axonos.loot.runtime;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Holder;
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
        HolderGetter.Provider permissive = new HolderGetter.Provider() {
            @Override
            public <T> Optional<? extends HolderGetter<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
                return registries.<T>lookup(key).map(AnyOwnerGetter::new);
            }
        };
        return permissive.createSerializationContext(JsonOps.INSTANCE);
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

     
    public static RegistryOps<JsonElement> decodeOps(HolderGetter.Provider registries) {
        return registries.createSerializationContext(JsonOps.INSTANCE);
    }

    public static JsonElement encode(LootTable table, HolderGetter.Provider registries) {
        return LootTable.DIRECT_CODEC.encodeStart(encodeOps(registries), table).getOrThrow();
    }

    public static LootTable decode(JsonElement json, HolderGetter.Provider registries) {
        return LootTable.DIRECT_CODEC.parse(decodeOps(registries), json).getOrThrow();
    }
}
