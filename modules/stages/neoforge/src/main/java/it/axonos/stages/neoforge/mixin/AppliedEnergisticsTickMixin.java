package it.axonos.stages.neoforge.mixin;

import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.IGridTickable;
import appeng.api.networking.ticking.TickRateModulation;
import it.axonos.stages.server.RecipeGuard;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;


@Pseudo
@Mixin(targets = "appeng.me.service.TickManagerService", remap = false)
public abstract class AppliedEnergisticsTickMixin {

    @Redirect(method = "unsafeTickingRequest", require = 0, at = @At(value = "INVOKE",
        target = "Lappeng/api/networking/ticking/IGridTickable;tickingRequest(Lappeng/api/networking/IGridNode;I)Lappeng/api/networking/ticking/TickRateModulation;"))
    private TickRateModulation axonos_stages$guard(IGridTickable tickable, IGridNode node, int ticks) {
        if (!(node.getOwner() instanceof BlockEntity machine)) {
            return tickable.tickingRequest(node, ticks);
        }
        if (RecipeGuard.isStopped(machine)) {
            return TickRateModulation.SLOWER;
        }
        RecipeGuard.enter(machine);
        try {
            return tickable.tickingRequest(node, ticks);
        } finally {
            RecipeGuard.exit(machine);
        }
    }
}
