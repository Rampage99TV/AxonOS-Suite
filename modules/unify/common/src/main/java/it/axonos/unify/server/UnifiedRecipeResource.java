package it.axonos.unify.server;

import com.google.gson.JsonObject;
import net.minecraft.server.packs.resources.Resource;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;


public final class UnifiedRecipeResource extends Resource {

    private final Resource fallback;
    private final Runnable onFallback;

    public UnifiedRecipeResource(JsonObject json, Resource original, Resource fallback, Runnable onFallback) {
        super(original.source(), () -> new ByteArrayInputStream(json.toString().getBytes(StandardCharsets.UTF_8)), original::metadata);
        this.fallback = fallback;
        this.onFallback = onFallback;
    }

    public Resource fallBack() {
        onFallback.run();
        return fallback;
    }
}
