package it.axonos.stages.mixin;

import it.axonos.stages.server.RecipeGuard;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {

    @Inject(method = "clicked", at = @At("HEAD"))
    private void axonos_stages$enter(int slot, int button, ContainerInput type, Player player, CallbackInfo ci) {
        if (!player.level().isClientSide()) {
            RecipeGuard.enter(player);
        }
    }

    @Inject(method = "clicked", at = @At("RETURN"))
    private void axonos_stages$exit(int slot, int button, ContainerInput type, Player player, CallbackInfo ci) {
        if (!player.level().isClientSide()) {
            RecipeGuard.exit();
        }
    }
}
