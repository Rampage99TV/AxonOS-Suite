package it.axonos.stages.mixin;

import it.axonos.stages.StageLocks;
import it.axonos.stages.model.StageDefinition;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(CampfireBlockEntity.class)
public abstract class CampfireBlockEntityMixin {

    @Inject(method = "placeFood", at = @At("HEAD"), cancellable = true)
    private void axonos_stages$checkRecipe(@Nullable LivingEntity entity, ItemStack stack, int cookTime,
                                           CallbackInfoReturnable<Boolean> cir) {
        if (!(entity instanceof Player player) || player.level().isClientSide) {
            return;
        }
        StageDefinition stage = player.level().getRecipeManager()
            .getRecipeFor(RecipeType.CAMPFIRE_COOKING, new SingleRecipeInput(stack), player.level())
            .map(recipe -> StageLocks.recipe(player, recipe))
            .orElse(null);
        if (StageLocks.deny(player, stage)) {
            cir.setReturnValue(false);
        }
    }
}
