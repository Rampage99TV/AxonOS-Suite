package it.axonos.recipes.server;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

 
public final class CustomRecipeResource extends Resource {

     
    private static final Set<ResourceKey<?>> SKIPPED = ConcurrentHashMap.newKeySet();

    @Nullable
    private final Resource fallback;

    public CustomRecipeResource(PackResources source, IoSupplier<InputStream> streamSupplier, @Nullable Resource fallback) {
        super(source, streamSupplier);
        this.fallback = fallback;
    }

     
    @Nullable
    public Resource fallback() {
        return fallback;
    }

    public static void markSkipped(ResourceKey<?> key) {
        SKIPPED.add(key);
    }

     
    public static boolean consumeSkipped(ResourceKey<?> key) {
        return SKIPPED.remove(key);
    }
}
