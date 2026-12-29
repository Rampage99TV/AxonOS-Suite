package it.axonos.items.mixin;

import com.mojang.serialization.Codec;
import it.axonos.items.DisabledItems;
import it.axonos.items.server.RecipeFilter;
import it.axonos.items.server.ServerItems;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {

    @Shadow
    private RecipeMap recipes;

    @Redirect(method = "prepare(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)Lnet/minecraft/world/item/crafting/RecipeMap;",
        at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
            target = "Lnet/minecraft/world/item/crafting/Recipe;CODEC:Lcom/mojang/serialization/Codec;"))
    private Codec<Recipe<?>> axonos_items$dropExtraOutputs() {
        return RecipeFilter.withoutExtraOutputs(Recipe.CODEC);
    }

    @Inject(method = "finalizeRecipeLoading", at = @At("HEAD"))
    private void axonos_items$removeImpossible(FeatureFlagSet features, CallbackInfo ci) {
        this.recipes = RecipeFilter.apply(this.recipes);
        ServerItems.onTagsReady();
    }

    @Inject(method = "isIngredientEnabled", at = @At("HEAD"), cancellable = true)
    private static void axonos_items$allowOtherChoices(FeatureFlagSet features, Ingredient ingredient, CallbackInfoReturnable<Boolean> cir) {
        if (!DisabledItems.server().isEmpty()) {
            cir.setReturnValue(ingredient.items().allMatch(item -> DisabledItems.contains(item.value()) || item.value().isEnabled(features)));
        }
    }
}
