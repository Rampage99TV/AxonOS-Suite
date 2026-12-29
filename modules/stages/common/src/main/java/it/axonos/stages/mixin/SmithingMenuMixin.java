package it.axonos.stages.mixin;

import it.axonos.stages.StageLocks;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmithingRecipe;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;


@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin extends ItemCombinerMenu {

    protected SmithingMenuMixin(@Nullable MenuType<?> type, int containerId, Inventory inventory, ContainerLevelAccess access) {
        super(type, containerId, inventory, access);
    }

    @ModifyVariable(method = "createResult", at = @At("STORE"), ordinal = 0)
    private List<RecipeHolder<SmithingRecipe>> axonos_stages$filterRecipes(List<RecipeHolder<SmithingRecipe>> found) {
        List<RecipeHolder<SmithingRecipe>> allowed = found.stream()
            .filter(recipe -> StageLocks.recipe(this.player, recipe) == null)
            .toList();
        if (allowed.isEmpty() && !found.isEmpty()) {
            StageLocks.deny(this.player, StageLocks.recipe(this.player, found.get(0)));
        }
        return allowed;
    }
}
