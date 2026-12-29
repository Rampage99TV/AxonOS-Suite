package it.axonos.stages.mixin;

import it.axonos.stages.StageLocks;
import it.axonos.stages.StageOwned;
import it.axonos.stages.model.StageDefinition;
import it.axonos.stages.server.RecipeGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;


@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {

    @Shadow
    public abstract Block getBlock();

    @Shadow
    protected abstract BlockState asState();

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void axonos_stages$checkUseItemOn(ItemStack stack, Level level, Player player, InteractionHand hand, BlockHitResult hit,
                                              CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (StageLocks.deny(player, StageLocks.block(player, this.getBlock()))) {
            cir.setReturnValue(ItemInteractionResult.FAIL);
        } else if (!level.isClientSide) {
            axonos_stages$touch(level, player, hit);
        }
    }

    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    private void axonos_stages$checkUse(Level level, Player player, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (StageLocks.deny(player, StageLocks.block(player, this.getBlock()))) {
            cir.setReturnValue(InteractionResult.FAIL);
        } else if (!level.isClientSide) {
            axonos_stages$touch(level, player, hit);
        }
    }

    @Unique
    private static void axonos_stages$touch(Level level, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(hit.getBlockPos()) instanceof StageOwned owned)) {
            return;
        }
        if (owned.axonos_stages$getOwner() == null) {
            owned.axonos_stages$setOwner(player.getUUID());
        }
        StageDefinition blocked = owned.axonos_stages$getBlocked();
        if (blocked != null) {
            StageLocks.deny(player, StageLocks.missing(player, List.of(blocked)));
        }
    }

    @Inject(method = "entityInside", at = @At("HEAD"))
    private void axonos_stages$enterInside(Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (level.isClientSide || !this.asState().hasBlockEntity()) {
            return;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) {
            RecipeGuard.pause();
        } else {
            RecipeGuard.enterInside(blockEntity);
        }
    }

    @Inject(method = "entityInside", at = @At("RETURN"))
    private void axonos_stages$exitInside(Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (!level.isClientSide && this.asState().hasBlockEntity()) {
            RecipeGuard.exit();
        }
    }

    @Inject(method = {"tick", "randomTick"}, at = @At("HEAD"))
    private void axonos_stages$enterTick(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        BlockEntity blockEntity = this.asState().hasBlockEntity() ? level.getBlockEntity(pos) : null;
        if (blockEntity == null) {
            RecipeGuard.pause();
        } else {
            RecipeGuard.enter(blockEntity);
        }
    }

    @Inject(method = {"tick", "randomTick"}, at = @At("RETURN"))
    private void axonos_stages$exitTick(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        RecipeGuard.exit();
    }
}
