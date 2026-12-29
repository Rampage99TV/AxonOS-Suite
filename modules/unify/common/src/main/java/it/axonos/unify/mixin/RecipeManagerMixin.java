package it.axonos.unify.mixin;

import it.axonos.unify.server.RecipeUnifier;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;


@Mixin(value = RecipeManager.class, priority = 1100)
public abstract class RecipeManagerMixin {

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/crafting/RecipeMap;create(Lnet/minecraft/core/HolderLookup;)Lnet/minecraft/world/item/crafting/RecipeMap;"))
    private HolderLookup<Recipe<?>> axonos_unify$skipDuplicates(HolderLookup<Recipe<?>> recipes) {
        return RecipeUnifier.withoutDuplicates(recipes);
    }
}
