package it.axonos.stages.neoforge.mixin.optional;

import it.axonos.stages.server.RecipeGuard;
import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;


@Pseudo
@Mixin(targets = {"me.desht.pneumaticcraft.common.recipes.RecipeCache", "me.desht.pneumaticcraft.common.recipes.VanillaRecipeCache"}, remap = false)
public abstract class PneumaticRecipeCacheMixin {

    @Redirect(method = "getCachedRecipe", require = 0, at = @At(value = "INVOKE",
        target = "Lit/unimi/dsi/fastutil/ints/Int2ObjectLinkedOpenHashMap;containsKey(I)Z"))
    private boolean axonos_stages$skipRead(Int2ObjectLinkedOpenHashMap<Object> cache, int key) {
        return !RecipeGuard.isGuarding() && cache.containsKey(key);
    }

    @Redirect(method = "getCachedRecipe", require = 0, at = @At(value = "INVOKE",
        target = "Lit/unimi/dsi/fastutil/ints/Int2ObjectLinkedOpenHashMap;put(ILjava/lang/Object;)Ljava/lang/Object;"))
    private Object axonos_stages$skipWrite(Int2ObjectLinkedOpenHashMap<Object> cache, int key, Object recipe) {
        return RecipeGuard.isGuarding() ? null : cache.put(key, recipe);
    }
}
