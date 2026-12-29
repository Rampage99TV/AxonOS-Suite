package it.axonos.items.mixin;

import it.axonos.items.server.ServerItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagLoader;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.Map;


@Mixin(TagLoader.class)
public abstract class TagLoaderMixin<T> {

    @Shadow
    @Final
    private String directory;

    @Inject(method = "build(Ljava/util/Map;)Ljava/util/Map;", at = @At("RETURN"), cancellable = true)
    private void axonos_items$removeDisabled(CallbackInfoReturnable<Map<ResourceLocation, Collection<T>>> cir) {
        if (this.directory.equals(Registries.tagsDirPath(Registries.ITEM))) {
            cir.setReturnValue(ServerItems.filterTags(cir.getReturnValue()));
        }
    }
}
