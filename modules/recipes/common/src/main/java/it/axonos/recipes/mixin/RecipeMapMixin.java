package it.axonos.recipes.mixin;

import it.axonos.recipes.server.RecipeInjector;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.stream.Stream;

 
@Mixin(RecipeMap.class)
public abstract class RecipeMapMixin {

    @Redirect(
        method = "create",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/HolderLookup;listElements()Ljava/util/stream/Stream;"))
    private static Stream<Holder.Reference<Recipe<?>>> axonos_recipes$skipDisabled(HolderLookup<Recipe<?>> recipes) {
        return RecipeInjector.withoutDisabled(recipes.listElements());
    }
}
