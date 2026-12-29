package it.axonos.stages.mixin;

import it.axonos.stages.StageLocks;
import it.axonos.stages.server.ServerStages;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(ItemStack.class)
public abstract class ItemStackMixin {

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void axonos_stages$checkUse(Level level, Player player, InteractionHand hand,
                                        CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (StageLocks.deny(player, StageLocks.item(player, self))) {
            cir.setReturnValue(InteractionResultHolder.fail(self));
        }
    }

    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void axonos_stages$checkUseOn(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        Player player = context.getPlayer();
        if (player != null && StageLocks.deny(player, StageLocks.item(player, (ItemStack) (Object) this))) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    @Inject(method = "onCraftedBy", at = @At("HEAD"))
    private void axonos_stages$countCrafted(Level level, Player player, int amount, CallbackInfo ci) {
        if (player instanceof ServerPlayer serverPlayer) {
            ServerStages.onCrafted(serverPlayer, (ItemStack) (Object) this, amount);
        }
    }
}
