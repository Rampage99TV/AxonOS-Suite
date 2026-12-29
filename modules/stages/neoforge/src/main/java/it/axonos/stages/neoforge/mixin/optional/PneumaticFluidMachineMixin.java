package it.axonos.stages.neoforge.mixin.optional;

import it.axonos.stages.server.WaitingMachines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Pseudo
@Mixin(targets = {"me.desht.pneumaticcraft.common.block.entity.processing.ThermoPlantBlockEntity",
    "me.desht.pneumaticcraft.common.block.entity.processing.RefineryControllerBlockEntity"}, remap = false)
public abstract class PneumaticFluidMachineMixin {

    @Shadow(remap = false)
    private boolean searchForRecipe;

    @Unique
    private int axonos_stages$round;

    @Inject(method = "tickServer", at = @At("HEAD"), require = 0)
    private void axonos_stages$forget(CallbackInfo ci) {
        int round = WaitingMachines.round();
        if (this.axonos_stages$round != round) {
            this.axonos_stages$round = round;
            this.searchForRecipe = true;
        }
    }
}
