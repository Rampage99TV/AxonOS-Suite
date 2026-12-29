package it.axonos.stages.mixin;

import it.axonos.stages.server.RecipeGuard;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(AbstractFurnaceMenu.class)
public abstract class AbstractFurnaceMenuMixin {

    @Inject(method = "canSmelt", at = @At("HEAD"))
    private void axonos_stages$pause(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        RecipeGuard.pause();
    }

    @Inject(method = "canSmelt", at = @At("RETURN"))
    private void axonos_stages$resume(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        RecipeGuard.resume();
    }
}
