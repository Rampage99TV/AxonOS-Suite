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
@Mixin(targets = "org.cyclops.cyclopscore.datastructure.SingleCache", remap = false)
public abstract class CyclopsRecipeCacheMixin {

    @Shadow
    private boolean initialized;

    @Unique
    private int axonos_stages$round;

    @Inject(method = "get", at = @At("HEAD"), require = 0)
    private void axonos_stages$forget(Object key, CallbackInfoReturnable<Object> cir) {
        int round = WaitingMachines.round();
        if (this.axonos_stages$round != round) {
            this.axonos_stages$round = round;
            this.initialized = false;
        }
    }
}
