package it.axonos.recipes.mixin;

import it.axonos.recipes.server.RecipeInjector;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

 
@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {

    @ModifyArg(
        method = "<init>",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/RecipeMap;create(Lnet/minecraft/core/HolderLookup;)Lnet/minecraft/world/item/crafting/RecipeMap;"))
    private HolderLookup<Recipe<?>> axonos_recipes$skipDisabled(HolderLookup<Recipe<?>> recipes) {
        return RecipeInjector.withoutDisabled(recipes);
    }
}
