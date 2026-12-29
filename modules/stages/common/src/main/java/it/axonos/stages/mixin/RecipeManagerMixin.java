package it.axonos.stages.mixin;

import it.axonos.stages.server.RecipeGuard;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {

    @Shadow
    public abstract <I extends RecipeInput, T extends Recipe<I>> List<RecipeHolder<T>> getAllRecipesFor(RecipeType<T> type);

    @Inject(method = {
        "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/crafting/RecipeHolder;)Ljava/util/Optional;",
        "getRecipesFor"}, at = @At("HEAD"))
    private void axonos_stages$pause(CallbackInfoReturnable<?> cir) {
        RecipeGuard.pause();
    }

    @Inject(method = "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/crafting/RecipeHolder;)Ljava/util/Optional;",
        at = @At("RETURN"), cancellable = true)
    private <I extends RecipeInput, T extends Recipe<I>> void axonos_stages$filterRecipe(
        RecipeType<T> type, I input, Level level, @Nullable RecipeHolder<T> last, CallbackInfoReturnable<Optional<RecipeHolder<T>>> cir) {
        RecipeGuard.resume();
        Optional<RecipeHolder<T>> found = cir.getReturnValue();
        if (found.isEmpty() || !RecipeGuard.refuses(found.get())) {
            return;
        }
        List<RecipeHolder<T>> candidates = this.getAllRecipesFor(type).stream().filter(recipe -> !RecipeGuard.refuses(recipe)).toList();
        RecipeGuard.pause();
        Optional<RecipeHolder<T>> allowed = candidates.stream().filter(recipe -> recipe.value().matches(input, level)).findFirst();
        RecipeGuard.resume();
        if (allowed.isEmpty()) {
            RecipeGuard.refused(found.get(), input);
        }
        cir.setReturnValue(allowed);
    }

    @Inject(method = "getRecipesFor", at = @At("RETURN"), cancellable = true)
    private <I extends RecipeInput, T extends Recipe<I>> void axonos_stages$filterRecipes(
        RecipeType<T> type, I input, Level level, CallbackInfoReturnable<List<RecipeHolder<T>>> cir) {
        RecipeGuard.resume();
        List<RecipeHolder<T>> found = cir.getReturnValue();
        if (found.stream().noneMatch(RecipeGuard::refuses)) {
            return;
        }
        List<RecipeHolder<T>> allowed = new ArrayList<>(found);
        allowed.removeIf(RecipeGuard::refuses);
        if (allowed.isEmpty()) {
            RecipeGuard.refused(found.get(0), input);
        }
        cir.setReturnValue(allowed);
    }
}
