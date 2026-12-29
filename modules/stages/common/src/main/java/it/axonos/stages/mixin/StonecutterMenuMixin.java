package it.axonos.stages.mixin;

import it.axonos.stages.StageLocks;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;


@Mixin(StonecutterMenu.class)
public abstract class StonecutterMenuMixin {

    @Unique
    private Player axonos_stages$player;

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
        at = @At("TAIL"))
    private void axonos_stages$rememberPlayer(int containerId, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        this.axonos_stages$player = inventory.player;
    }

    @ModifyVariable(method = "setupResultSlot", at = @At("STORE"), ordinal = 0)
    private Optional<RecipeHolder<StonecutterRecipe>> axonos_stages$checkRecipe(Optional<RecipeHolder<StonecutterRecipe>> selected) {
        Player player = this.axonos_stages$player;
        if (player == null || selected.isEmpty()) {
            return selected;
        }
        return StageLocks.deny(player, StageLocks.recipe(player, selected.get())) ? Optional.empty() : selected;
    }
}
