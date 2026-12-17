package it.axonos.recipes.mixin;

import com.google.gson.JsonElement;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Decoder;
import it.axonos.recipes.AxonRecipesCommon;
import it.axonos.recipes.server.CustomRecipeResource;
import it.axonos.recipes.server.SkippableRegistration;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

 
@Mixin(targets = "net.minecraft.resources.RegistryLoadTask$PendingRegistration")
public abstract class RecipeLoadFallbackMixin implements SkippableRegistration {

    @Shadow
    @Final
    private ResourceKey<?> key;

    @Shadow
    @Final
    private Either<?, Exception> value;

    @Shadow
    public static <T> Either<T, Exception> loadFromResource(Decoder<T> elementDecoder, RegistryOps<JsonElement> ops,
                                                            ResourceKey<T> elementKey, Resource thunk) {
        throw new AssertionError();
    }

    @Inject(method = "loadFromResource", at = @At("RETURN"), cancellable = true)
    private static <T> void axonos_recipes$fallBack(Decoder<T> elementDecoder, RegistryOps<JsonElement> ops, ResourceKey<T> elementKey,
                                                    Resource thunk, CallbackInfoReturnable<Either<T, Exception>> cir) {
        if (!(thunk instanceof CustomRecipeResource custom) || cir.getReturnValue().right().isEmpty()) {
            return;
        }
        Exception error = cir.getReturnValue().right().get();
        Throwable cause = error.getCause() != null ? error.getCause() : error;
        if (custom.fallback() != null) {
            AxonRecipesCommon.LOGGER.error("AxonOS custom recipe {} does not load ({}): using the data pack recipe instead",
                elementKey.identifier(), cause.getMessage());
            cir.setReturnValue(loadFromResource(elementDecoder, ops, elementKey, custom.fallback()));
        } else {
            AxonRecipesCommon.LOGGER.error("AxonOS custom recipe {} does not load ({}): skipped", elementKey.identifier(), cause.getMessage());
            CustomRecipeResource.markSkipped(elementKey);
        }
    }

    @Override
    public boolean axonos_recipes$isSkipped() {
        return value.right().isPresent() && CustomRecipeResource.consumeSkipped(key);
    }
}
