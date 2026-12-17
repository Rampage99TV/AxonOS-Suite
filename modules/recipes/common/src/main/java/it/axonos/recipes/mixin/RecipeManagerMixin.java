package it.axonos.recipes.mixin;

import com.google.gson.JsonElement;
import it.axonos.recipes.server.RecipeInjector;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Map;


@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {

    @ModifyVariable(
        method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
        at = @At("HEAD"),
        argsOnly = true,
        ordinal = 0)
    private Map<ResourceLocation, JsonElement> axonos_recipes$injectCustomRecipes(Map<ResourceLocation, JsonElement> recipes) {
        return RecipeInjector.apply(recipes);
    }
}
