package it.axonos.stages.mixin;

import it.axonos.stages.server.RecipeGuard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {

    @Inject(method = "tickNonPassenger", at = @At("HEAD"))
    private void axonos_stages$enter(Entity entity, CallbackInfo ci) {
        RecipeGuard.enter(entity);
    }

    @Inject(method = "tickNonPassenger", at = @At("RETURN"))
    private void axonos_stages$exit(Entity entity, CallbackInfo ci) {
        RecipeGuard.exit();
    }
}
