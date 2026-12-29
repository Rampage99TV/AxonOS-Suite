package it.axonos.stages.mixin;

import it.axonos.stages.StageLocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(Player.class)
public abstract class PlayerMixin {

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void axonos_stages$checkAttack(Entity target, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (StageLocks.deny(self, StageLocks.item(self, self.getMainHandItem()))) {
            ci.cancel();
        }
    }

    @Inject(method = "stabAttack", at = @At("HEAD"), cancellable = true)
    private void axonos_stages$checkStab(EquipmentSlot slot, Entity target, float damage, boolean dealsDamage, boolean knockback, boolean dismounts,
                                         CallbackInfoReturnable<Boolean> cir) {
        Player self = (Player) (Object) this;
        if (StageLocks.deny(self, StageLocks.item(self, self.getItemBySlot(slot)))) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
    private void axonos_stages$checkInteract(Entity target, InteractionHand hand, Vec3 location, CallbackInfoReturnable<InteractionResult> cir) {
        Player self = (Player) (Object) this;
        if (StageLocks.deny(self, StageLocks.item(self, self.getItemInHand(hand)))) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    @Inject(method = "blockActionRestricted", at = @At("HEAD"), cancellable = true)
    private void axonos_stages$checkMining(Level level, BlockPos pos, GameType gameType, CallbackInfoReturnable<Boolean> cir) {
        Player self = (Player) (Object) this;
        if (StageLocks.deny(self, StageLocks.item(self, self.getMainHandItem()))) {
            cir.setReturnValue(true);
        }
    }
}
