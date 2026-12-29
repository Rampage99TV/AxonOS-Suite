package it.axonos.items.mixin;

import com.google.gson.JsonElement;
import it.axonos.items.server.RecipeFilter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Map;


@Mixin(value = RecipeManager.class, priority = 1100)
public abstract class RecipeManagerMixin {

    @ModifyVariable(
        method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
        at = @At("HEAD"),
        argsOnly = true,
        ordinal = 0)
    private Map<ResourceLocation, JsonElement> axonos_items$dropExtraOutputs(Map<ResourceLocation, JsonElement> recipes) {
        return RecipeFilter.withoutExtraOutputs(recipes);
    }
}
