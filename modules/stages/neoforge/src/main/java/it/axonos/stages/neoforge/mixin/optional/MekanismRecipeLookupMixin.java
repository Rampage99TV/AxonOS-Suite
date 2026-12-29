package it.axonos.stages.neoforge.mixin.optional;

import it.axonos.stages.server.WaitingMachines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Pseudo
@Mixin(targets = "mekanism.common.recipe.lookup.monitor.RecipeCacheLookupMonitor", remap = false)
public abstract class MekanismRecipeLookupMixin {

    @Shadow
    protected boolean hasNoRecipe;

    @Unique
    private int axonos_stages$round;

    @Inject(method = "hasNoRecipe", at = @At("HEAD"), require = 0)
    private void axonos_stages$forget(int index, CallbackInfoReturnable<Boolean> cir) {
        int round = WaitingMachines.round();
        if (this.axonos_stages$round != round) {
            this.axonos_stages$round = round;
            this.hasNoRecipe = false;
        }
    }
}
