package it.axonos.stages.neoforge.mixin.optional;

import it.axonos.stages.server.RecipeGuard;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;


@Pseudo
@Mixin(targets = "me.desht.pneumaticcraft.common.recipes.PneumaticCraftRecipeType", remap = false)
public abstract class PneumaticRecipeTypeMixin {

    @Inject(method = "getRecipeMap", at = @At("HEAD"), require = 0)
    private void axonos_stages$pause(Level level, CallbackInfoReturnable<Map<?, ?>> cir) {
        RecipeGuard.pause();
    }

    @Inject(method = "getRecipeMap", at = @At("RETURN"), require = 0)
    private void axonos_stages$resume(Level level, CallbackInfoReturnable<Map<?, ?>> cir) {
        RecipeGuard.resume();
    }
}
