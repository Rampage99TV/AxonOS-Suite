package it.axonos.items.mixin;

import it.axonos.items.DisabledItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionBrewing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(PotionBrewing.class)
public abstract class PotionBrewingMixin {

    @Shadow
    public abstract ItemStack mix(ItemStack reagent, ItemStack container);

    @Inject(method = "hasMix", at = @At("RETURN"), cancellable = true)
    private void axonos_items$refuseDisabled(ItemStack container, ItemStack reagent, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && DisabledItems.contains(mix(reagent, container))) {
            cir.setReturnValue(false);
        }
    }
}
