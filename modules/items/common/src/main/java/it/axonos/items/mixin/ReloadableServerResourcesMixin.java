package it.axonos.items.mixin;

import it.axonos.items.server.RecipeFilter;
import it.axonos.items.server.ServerItems;
import net.minecraft.server.ReloadableServerResources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(ReloadableServerResources.class)
public abstract class ReloadableServerResourcesMixin {

    @Inject(method = "updateRegistryTags()V", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;invalidateCache()V"))
    private void axonos_items$filterRecipes(CallbackInfo ci) {
        ReloadableServerResources self = (ReloadableServerResources) (Object) this;
        RecipeFilter.apply(self.getRecipeManager(), self.fullRegistries().get());
        ServerItems.onTagsReady();
    }
}
