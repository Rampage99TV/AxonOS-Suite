package it.axonos.stages.mixin;

import it.axonos.stages.StageLocks;
import it.axonos.stages.server.ServerStages;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Optional;


@Mixin(CraftingMenu.class)
public abstract class CraftingMenuMixin {

    @ModifyVariable(method = "slotChangedCraftingGrid", at = @At("STORE"), ordinal = 0)
    private static Optional<RecipeHolder<CraftingRecipe>> axonos_stages$filterRecipe(
        Optional<RecipeHolder<CraftingRecipe>> found, AbstractContainerMenu menu, ServerLevel level, Player player,
        CraftingContainer container, ResultContainer result, @Nullable RecipeHolder<CraftingRecipe> hint) {
        if (found.isEmpty() || StageLocks.recipe(player, found.get()) == null) {
            return found;
        }
        Optional<RecipeHolder<CraftingRecipe>> allowed = ServerStages.firstAllowed(level, RecipeType.CRAFTING, container.asCraftInput(),
            recipe -> StageLocks.recipe(player, recipe) == null);
        if (allowed.isEmpty()) {
            StageLocks.deny(player, StageLocks.recipe(player, found.get()));
        }
        return allowed;
    }
}
