package it.axonos.stages.mixin;

import it.axonos.stages.StageLocks;
import it.axonos.stages.server.ServerStages;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Optional;


@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin extends ItemCombinerMenu {

    protected SmithingMenuMixin(@Nullable MenuType<?> type, int containerId, Inventory inventory, ContainerLevelAccess access,
                                ItemCombinerMenuSlotDefinition slots) {
        super(type, containerId, inventory, access, slots);
    }

    @ModifyVariable(method = "createResult", at = @At("STORE"), ordinal = 0)
    private Optional<RecipeHolder<SmithingRecipe>> axonos_stages$filterRecipe(Optional<RecipeHolder<SmithingRecipe>> found) {
        if (found.isEmpty() || StageLocks.recipe(this.player, found.get()) == null || !(this.player.level() instanceof ServerLevel level)) {
            return found;
        }
        SmithingRecipeInput input = new SmithingRecipeInput(this.inputSlots.getItem(0), this.inputSlots.getItem(1), this.inputSlots.getItem(2));
        Optional<RecipeHolder<SmithingRecipe>> allowed = ServerStages.firstAllowed(level, RecipeType.SMITHING, input,
            recipe -> StageLocks.recipe(this.player, recipe) == null);
        if (allowed.isEmpty()) {
            StageLocks.deny(this.player, StageLocks.recipe(this.player, found.get()));
        }
        return allowed;
    }
}
