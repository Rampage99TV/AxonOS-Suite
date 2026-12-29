package it.axonos.stages.mixin;

import it.axonos.stages.server.RecipeGuard;
import it.axonos.stages.server.ServerStages;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {

    @Inject(method = "tickServer", at = @At("HEAD"))
    private void axonos_stages$reset(CallbackInfo ci) {
        RecipeGuard.reset();
        ServerStages.link();
    }
}
