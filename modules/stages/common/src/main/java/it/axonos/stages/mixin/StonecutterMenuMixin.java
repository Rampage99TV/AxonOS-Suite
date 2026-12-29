package it.axonos.stages.mixin;

import it.axonos.stages.StageLocks;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;


@Mixin(StonecutterMenu.class)
public abstract class StonecutterMenuMixin {

    @Shadow
    private List<RecipeHolder<StonecutterRecipe>> recipes;

    @Unique
    private Player axonos_stages$player;

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
        at = @At("TAIL"))
    private void axonos_stages$rememberPlayer(int containerId, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        this.axonos_stages$player = inventory.player;
    }

    @Inject(method = "setupRecipeList", at = @At("TAIL"))
    private void axonos_stages$filterRecipes(Container container, ItemStack input, CallbackInfo ci) {
        Player player = this.axonos_stages$player;
        if (player == null || this.recipes.isEmpty()) {
            return;
        }
        List<RecipeHolder<StonecutterRecipe>> allowed = new ArrayList<>(this.recipes);
        if (allowed.removeIf(recipe -> StageLocks.recipe(player, recipe) != null)) {
            if (allowed.isEmpty()) {
                StageLocks.deny(player, StageLocks.recipe(player, this.recipes.get(0)));
            }
            this.recipes = allowed;
        }
    }
}
