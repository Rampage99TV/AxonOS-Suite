package it.axonos.stages.neoforge.mixin.optional;

import it.axonos.stages.server.RecipeGuard;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;


@Pseudo
@Mixin(targets = "blusunrize.immersiveengineering.common.blocks.metal.CrafterPatternInventory", remap = false)
public abstract class ImmersiveAssemblerMixin {

    @Unique
    private static final int AXONOS_STAGES$GRID = 3;

    @Shadow
    @Final
    public NonNullList<ItemStack> inv;

    @Shadow
    public Recipe<CraftingInput> recipe;

    @Unique
    @Nullable
    private RecipeHolder<CraftingRecipe> axonos_stages$found;

    @Inject(method = "recalculateOutput", at = @At("HEAD"), require = 0)
    private void axonos_stages$pause(Level level, CallbackInfo ci) {
        RecipeGuard.pause();
    }

    @Inject(method = "recalculateOutput", at = @At("RETURN"), require = 0)
    private void axonos_stages$resume(Level level, CallbackInfo ci) {
        RecipeGuard.resume();
    }

    @Inject(method = "getQueries", at = @At("RETURN"), cancellable = true, require = 0)
    private void axonos_stages$checkStage(Level level, CallbackInfoReturnable<List<?>> cir) {
        if (cir.getReturnValue() == null || !RecipeGuard.isGuarding()) {
            return;
        }
        if (this.axonos_stages$found == null || this.axonos_stages$found.value() != this.recipe) {
            this.axonos_stages$found = level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(holder -> holder.value() == this.recipe).findFirst().orElse(null);
        }
        if (this.axonos_stages$found == null) {
            this.recipe = null;
            cir.setReturnValue(null);
        } else if (RecipeGuard.refuses(this.axonos_stages$found)) {
            RecipeGuard.refused(this.axonos_stages$found,
                CraftingInput.of(AXONOS_STAGES$GRID, AXONOS_STAGES$GRID, this.inv.subList(0, AXONOS_STAGES$GRID * AXONOS_STAGES$GRID)));
            cir.setReturnValue(null);
        }
    }
}
