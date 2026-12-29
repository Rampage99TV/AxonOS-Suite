package it.axonos.stages.mixin;

import it.axonos.stages.server.RecipeGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {

    @Shadow
    @Final
    protected ServerPlayer player;

    @Inject(method = {"useItem", "useItemOn"}, at = @At("HEAD"))
    private void axonos_stages$enter(CallbackInfoReturnable<InteractionResult> cir) {
        RecipeGuard.enter(this.player);
    }

    @Inject(method = {"useItem", "useItemOn"}, at = @At("RETURN"))
    private void axonos_stages$exit(CallbackInfoReturnable<InteractionResult> cir) {
        RecipeGuard.exit();
    }
}
