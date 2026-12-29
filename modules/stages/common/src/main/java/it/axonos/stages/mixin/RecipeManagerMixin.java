package it.axonos.stages.mixin;

import it.axonos.stages.server.RecipeGuard;
import it.axonos.stages.server.ServerStages;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;


@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {

    @Inject(method = {
        "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/crafting/RecipeHolder;)Ljava/util/Optional;",
        "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;"},
        at = @At("HEAD"))
    private void axonos_stages$pause(CallbackInfoReturnable<?> cir) {
        RecipeGuard.pause();
    }

    @Inject(method = "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/crafting/RecipeHolder;)Ljava/util/Optional;",
        at = @At("RETURN"), cancellable = true)
    private <I extends RecipeInput, T extends Recipe<I>> void axonos_stages$filterHintedRecipe(
        RecipeType<T> type, I input, Level level, @Nullable RecipeHolder<T> last, CallbackInfoReturnable<Optional<RecipeHolder<T>>> cir) {
        axonos_stages$filter(type, input, level, cir);
    }

    @Inject(method = "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;",
        at = @At("RETURN"), cancellable = true)
    private <I extends RecipeInput, T extends Recipe<I>> void axonos_stages$filterRecipe(
        RecipeType<T> type, I input, Level level, CallbackInfoReturnable<Optional<RecipeHolder<T>>> cir) {
        axonos_stages$filter(type, input, level, cir);
    }

    @Unique
    private static <I extends RecipeInput, T extends Recipe<I>> void axonos_stages$filter(
        RecipeType<T> type, I input, Level level, CallbackInfoReturnable<Optional<RecipeHolder<T>>> cir) {
        RecipeGuard.resume();
        Optional<RecipeHolder<T>> found = cir.getReturnValue();
        if (found.isEmpty() || !(level instanceof ServerLevel serverLevel) || !RecipeGuard.refuses(found.get())) {
            return;
        }
        Optional<RecipeHolder<T>> allowed = ServerStages.firstAllowed(serverLevel, type, input, recipe -> !RecipeGuard.refuses(recipe));
        if (allowed.isEmpty()) {
            RecipeGuard.refused(found.get(), input);
        }
        cir.setReturnValue(allowed);
    }
}
