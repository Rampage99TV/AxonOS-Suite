package it.axonos.check.server;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;

import java.util.Optional;
import java.util.stream.Stream;


final class PlainOps {

    private PlainOps() {
    }

    static RegistryOps<JsonElement> of(HolderLookup.Provider registries) {
        HolderLookup.Provider unwrapped = new HolderLookup.Provider() {
            @Override
            public Stream<ResourceKey<? extends Registry<?>>> listRegistryKeys() {
                return registries.listRegistryKeys();
            }

            @Override
            public <T> Optional<HolderLookup.RegistryLookup<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
                return registries.<T>lookup(key).map(PlainOps::unwrap);
            }
        };
        return unwrapped.createSerializationContext(JsonOps.INSTANCE);
    }

    private static <T> HolderLookup.RegistryLookup<T> unwrap(HolderLookup.RegistryLookup<T> lookup) {
        HolderLookup.RegistryLookup<T> current = lookup;
        while (current instanceof HolderLookup.RegistryLookup.Delegate<T> delegate) {
            current = delegate.parent();
        }
        return current;
    }
}
