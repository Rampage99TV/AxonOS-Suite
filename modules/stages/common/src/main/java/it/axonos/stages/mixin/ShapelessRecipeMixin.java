package it.axonos.stages.mixin;

import it.axonos.stages.LockableIngredient;
import it.axonos.stages.server.RecipeGuard;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(ShapelessRecipe.class)
public abstract class ShapelessRecipeMixin {

    @Shadow
    @Final
    NonNullList<Ingredient> ingredients;

    @Inject(method = "matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z", at = @At("HEAD"), cancellable = true)
    private void axonos_stages$checkStage(CraftingInput input, Level level, CallbackInfoReturnable<Boolean> cir) {
        for (Ingredient ingredient : this.ingredients) {
            if (RecipeGuard.refuses((LockableIngredient) (Object) ingredient, null)) {
                cir.setReturnValue(false);
                return;
            }
        }
    }
}
