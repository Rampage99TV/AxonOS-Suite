package it.axonos.stages.mixin;

import it.axonos.stages.StageLocks;
import it.axonos.stages.server.RecipeGuard;
import it.axonos.stages.server.ServerStages;
import it.axonos.stages.server.WaitingMachines;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void axonos_stages$enter(CallbackInfo ci) {
        RecipeGuard.enter((ServerPlayer) (Object) this);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void axonos_stages$tick(CallbackInfo ci) {
        RecipeGuard.exit();
        ServerStages.tick((ServerPlayer) (Object) this);
    }

    @Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;", at = @At("HEAD"), cancellable = true)
    private void axonos_stages$checkDimension(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (transition.newLevel().dimension() != self.level().dimension()
            && StageLocks.deny(self, StageLocks.dimension(self, transition.newLevel().dimension().identifier()))) {
            self.setPortalCooldown();
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "awardKillScore", at = @At("HEAD"))
    private void axonos_stages$countKill(Entity killed, DamageSource source, CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (killed != self) {
            ServerStages.onKilled(self, killed);
        }
    }

    @Inject(method = "setGameMode", at = @At("RETURN"))
    private void axonos_stages$retryMachines(GameType gameMode, CallbackInfoReturnable<Boolean> cir) {
        WaitingMachines.retry();
    }
}
