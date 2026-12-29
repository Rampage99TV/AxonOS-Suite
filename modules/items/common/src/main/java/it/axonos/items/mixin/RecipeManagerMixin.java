package it.axonos.items.mixin;

import it.axonos.items.DisabledItems;
import it.axonos.items.server.RecipeFilter;
import it.axonos.items.server.ServerItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.Set;


@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {

    @Shadow
    @Final
    @Mutable
    private RecipeMap recipes;

    @Shadow
    @Final
    @Mutable
    private Collection<RecipeHolder<?>> learnableRecipes;

    @Unique
    private HolderLookup.RegistryLookup<Recipe<?>> axonos_items$registry;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void axonos_items$keepRegistry(HolderLookup.Provider registries, CallbackInfo ci) {
        this.axonos_items$registry = registries.lookupOrThrow(Registries.RECIPE);
    }

    @Inject(method = "finalizeRecipeLoading", at = @At("HEAD"))
    private void axonos_items$removeImpossible(FeatureFlagSet features, CallbackInfo ci) {
        Set<Recipe<?>> removed = RecipeFilter.impossible(this.recipes);
        if (!removed.isEmpty()) {
            this.recipes = RecipeMap.create(this.axonos_items$registry.filterElements(recipe -> !removed.contains(recipe)));
            this.learnableRecipes = this.learnableRecipes.stream().filter(recipe -> !removed.contains(recipe.value())).toList();
        }
        ServerItems.onTagsReady();
    }

    @Inject(method = "isIngredientEnabled", at = @At("HEAD"), cancellable = true)
    private static void axonos_items$allowOtherChoices(FeatureFlagSet features, Ingredient ingredient, CallbackInfoReturnable<Boolean> cir) {
        if (!DisabledItems.server().isEmpty()) {
            cir.setReturnValue(ingredient.items().allMatch(item -> DisabledItems.contains(item.value()) || item.value().isEnabled(features)));
        }
    }
}
