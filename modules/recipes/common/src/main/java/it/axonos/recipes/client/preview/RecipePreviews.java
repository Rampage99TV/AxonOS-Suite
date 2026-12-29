package it.axonos.recipes.client.preview;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import it.axonos.core.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;


public final class RecipePreviews {

    private static PreviewProvider provider;
    private static boolean resolved;

    @Nullable
    private static String lastFailure;
    private static final java.util.Set<String> LOGGED = new java.util.HashSet<>();

    private RecipePreviews() {
    }


    @Nullable
    public static PreviewProvider provider() {
        if (!resolved) {
            resolved = true;
            try {
                if (Services.PLATFORM.isModLoaded("jei")) {
                    provider = new JeiPreviewProvider();
                } else if (Services.PLATFORM.isModLoaded("roughlyenoughitems")) {
                    provider = new ReiPreviewProvider();
                } else if (Services.PLATFORM.isModLoaded("emi")) {
                    provider = new EmiPreviewProvider();
                }
            } catch (LinkageError e) {

                provider = null;
            }
        }
        return provider;
    }


    @Nullable
    public static String lastFailure() {
        return lastFailure;
    }


    public static void fail(String reason, @Nullable Throwable error) {
        lastFailure = reason;
        if (LOGGED.add(reason) && LOGGED.size() < 200) {
            if (error != null) {
                it.axonos.recipes.AxonRecipesCommon.LOGGER.warn("[recipe preview] {}", reason, error);
            } else {
                it.axonos.recipes.AxonRecipesCommon.LOGGER.info("[recipe preview] {}", reason);
            }
        }
    }


    public static void invalidate() {
        if (provider != null) {
            provider.invalidate();
        }
    }


    @Nullable
    public static RecipeHolder<?> decode(ResourceLocation id, JsonObject json) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return null;
        }
        try {
            RegistryOps<com.google.gson.JsonElement> ops = minecraft.level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            var result = Recipe.CODEC.parse(ops, json);
            result.error().ifPresent(error -> fail("Edited recipe does not decode on the client: " + error.message(), null));
            return result.result().map(recipe -> new RecipeHolder<>(id, recipe)).orElse(null);
        } catch (RuntimeException e) {
            fail("Edited recipe does not decode on the client: " + e, e);
            return null;
        }
    }


    @Nullable
    public static RecipePreview create(ResourceLocation id, @Nullable RecipeHolder<?> live) {
        PreviewProvider current = provider();
        if (current == null) {
            return null;
        }
        lastFailure = null;
        try {
            RecipePreview preview = current.create(id, current.supportsLive() ? live : null);
            if (preview == null && lastFailure == null) {
                fail(current.name() + " has no view for " + id, null);
            }
            return preview;
        } catch (RuntimeException | LinkageError e) {
            fail(current.name() + " failed for " + id + ": " + e, e);
            return null;
        }
    }
}
