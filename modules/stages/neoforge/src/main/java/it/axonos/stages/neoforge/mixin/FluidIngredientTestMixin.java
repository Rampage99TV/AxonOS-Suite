package it.axonos.stages.neoforge.mixin;

import it.axonos.stages.LockableIngredient;
import it.axonos.stages.server.RecipeGuard;
import net.neoforged.neoforge.fluids.crafting.CompoundFluidIngredient;
import net.neoforged.neoforge.fluids.crafting.CustomDisplayFluidIngredient;
import net.neoforged.neoforge.fluids.crafting.DataComponentFluidIngredient;
import net.neoforged.neoforge.fluids.crafting.DifferenceFluidIngredient;
import net.neoforged.neoforge.fluids.crafting.IntersectionFluidIngredient;
import net.neoforged.neoforge.fluids.crafting.SimpleFluidIngredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(value = {CompoundFluidIngredient.class, CustomDisplayFluidIngredient.class, DataComponentFluidIngredient.class, DifferenceFluidIngredient.class,
    IntersectionFluidIngredient.class, SimpleFluidIngredient.class}, remap = false)
public abstract class FluidIngredientTestMixin {

    @Inject(method = "test(Lnet/neoforged/neoforge/fluids/FluidStack;)Z", at = @At("HEAD"), cancellable = true)
    private void axonos_stages$checkStage(CallbackInfoReturnable<Boolean> cir) {
        if (RecipeGuard.refuses((LockableIngredient) this, null)) {
            cir.setReturnValue(false);
        }
    }
}
