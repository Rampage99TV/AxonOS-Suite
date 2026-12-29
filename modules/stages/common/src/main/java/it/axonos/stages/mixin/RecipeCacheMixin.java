package it.axonos.stages.mixin;

import it.axonos.stages.server.RecipeGuard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeCache;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;


@Mixin(RecipeCache.class)
public abstract class RecipeCacheMixin {

    @Inject(method = "get", at = @At("HEAD"))
    private void axonos_stages$pause(ServerLevel level, CraftingInput input, CallbackInfoReturnable<Optional<RecipeHolder<CraftingRecipe>>> cir) {
        RecipeGuard.pause();
    }

    @Inject(method = "get", at = @At("RETURN"), cancellable = true)
    private void axonos_stages$filterRecipe(ServerLevel level, CraftingInput input,
                                            CallbackInfoReturnable<Optional<RecipeHolder<CraftingRecipe>>> cir) {
        RecipeGuard.resume();
        Optional<RecipeHolder<CraftingRecipe>> found = cir.getReturnValue();
        if (found.isPresent() && RecipeGuard.refuses(found.get())) {
            RecipeGuard.refused(found.get(), input);
            cir.setReturnValue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level));
        }
    }
}
