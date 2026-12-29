package it.axonos.unify.mixin;

import it.axonos.unify.server.RecipeUnifier;
import net.minecraft.tags.TagLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;


@Mixin(TagLoader.class)
public abstract class TagLoaderMixin {

    @ModifyArg(method = "loadPendingTags", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/core/Registry;prepareTagReload(Lnet/minecraft/tags/TagLoader$LoadResult;)Lnet/minecraft/core/Registry$PendingTags;"))
    private static TagLoader.LoadResult<?> axonos_unify$rememberItemTags(TagLoader.LoadResult<?> tags) {
        RecipeUnifier.rememberTags(tags);
        return tags;
    }
}
