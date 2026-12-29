package it.axonos.stages.mixin;

import it.axonos.stages.StageOwned;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(BlockItem.class)
public abstract class BlockItemMixin {

    @Inject(method = "updateCustomBlockEntityTag(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)Z",
        at = @At("RETURN"))
    private static void axonos_stages$rememberOwner(Level level, @Nullable Player player, BlockPos pos, ItemStack stack,
                                                    CallbackInfoReturnable<Boolean> cir) {
        if (!level.isClientSide() && player != null && level.getBlockEntity(pos) instanceof StageOwned owned) {
            owned.axonos_stages$setOwner(player.getUUID());
        }
    }
}
