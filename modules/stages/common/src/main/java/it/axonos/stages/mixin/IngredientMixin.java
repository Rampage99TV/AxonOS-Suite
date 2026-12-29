package it.axonos.stages.mixin;

import it.axonos.stages.LockableIngredient;
import it.axonos.stages.server.RecipeGuard;
import it.axonos.stages.server.RecipeLinks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(Ingredient.class)
public abstract class IngredientMixin implements LockableIngredient {

    @Unique
    @Nullable
    private RecipeLinks.Link axonos_stages$link;

    @Override
    @Nullable
    public RecipeLinks.Link axonos_stages$getLink() {
        return this.axonos_stages$link;
    }

    @Override
    public void axonos_stages$setLink(@Nullable RecipeLinks.Link link) {
        this.axonos_stages$link = link;
    }

    @Inject(method = "test(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void axonos_stages$checkStage(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (RecipeGuard.refuses(this, stack)) {
            cir.setReturnValue(false);
        }
    }
}
