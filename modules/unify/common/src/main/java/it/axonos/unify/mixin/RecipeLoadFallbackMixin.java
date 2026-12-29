package it.axonos.unify.mixin;

import com.google.gson.JsonElement;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Decoder;
import it.axonos.unify.server.RecipeUnifier;
import it.axonos.unify.server.UnifiedRecipeResource;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(targets = "net.minecraft.resources.RegistryLoadTask$PendingRegistration")
public abstract class RecipeLoadFallbackMixin {

    @Shadow
    public static <T> Either<T, Exception> loadFromResource(Decoder<T> elementDecoder, RegistryOps<JsonElement> ops,
                                                            ResourceKey<T> elementKey, Resource thunk) {
        throw new AssertionError();
    }

    @Inject(method = "loadFromResource", at = @At("HEAD"))
    private static <T> void axonos_unify$checkSource(Decoder<T> elementDecoder, RegistryOps<JsonElement> ops, ResourceKey<T> elementKey,
                                                     Resource thunk, CallbackInfoReturnable<Either<T, Exception>> cir) {
        if (elementKey.isFor(Registries.RECIPE)) {
            RecipeUnifier.loading(elementKey.identifier(), thunk);
        }
    }

    @Inject(method = "loadFromResource", at = @At("RETURN"), cancellable = true)
    private static <T> void axonos_unify$fallBack(Decoder<T> elementDecoder, RegistryOps<JsonElement> ops, ResourceKey<T> elementKey,
                                                  Resource thunk, CallbackInfoReturnable<Either<T, Exception>> cir) {
        if (thunk instanceof UnifiedRecipeResource unified && cir.getReturnValue().right().isPresent()) {
            cir.setReturnValue(loadFromResource(elementDecoder, ops, elementKey, unified.fallBack()));
        }
    }
}
