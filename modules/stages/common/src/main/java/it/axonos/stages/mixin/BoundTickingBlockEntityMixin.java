package it.axonos.stages.mixin;

import it.axonos.stages.server.RecipeGuard;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(targets = "net.minecraft.world.level.chunk.LevelChunk$BoundTickingBlockEntity")
public abstract class BoundTickingBlockEntityMixin {

    @Shadow
    @Final
    private BlockEntity blockEntity;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void axonos_stages$enter(CallbackInfo ci) {
        if (this.blockEntity.getLevel() == null || this.blockEntity.getLevel().isClientSide()) {
            return;
        }
        if (RecipeGuard.isStopped(this.blockEntity)) {
            ci.cancel();
            return;
        }
        RecipeGuard.enter(this.blockEntity);
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void axonos_stages$exit(CallbackInfo ci) {
        RecipeGuard.exit(this.blockEntity);
    }
}
