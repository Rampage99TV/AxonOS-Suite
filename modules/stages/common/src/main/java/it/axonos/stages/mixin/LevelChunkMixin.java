package it.axonos.stages.mixin;

import it.axonos.stages.StageOwned;
import it.axonos.stages.server.RecipeGuard;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;


@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin {

    @Shadow
    @Final
    Level level;

    @Inject(method = "addAndRegisterBlockEntity", at = @At("HEAD"))
    private void axonos_stages$inheritOwner(BlockEntity blockEntity, CallbackInfo ci) {
        StageOwned owned = (StageOwned) blockEntity;
        if (!this.level.isClientSide() && owned.axonos_stages$getOwner() == null) {
            UUID owner = RecipeGuard.owner();
            if (owner != null) {
                owned.axonos_stages$setOwner(owner);
            }
        }
    }
}
