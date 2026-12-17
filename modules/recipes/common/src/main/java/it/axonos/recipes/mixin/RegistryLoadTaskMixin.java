package it.axonos.recipes.mixin;

import it.axonos.recipes.server.SkippableRegistration;
import net.minecraft.resources.RegistryLoadTask;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.stream.Stream;

 
@Mixin(RegistryLoadTask.class)
public abstract class RegistryLoadTaskMixin {

    @ModifyVariable(method = "registerElements", at = @At("HEAD"), argsOnly = true)
    private Stream<?> axonos_recipes$dropSkipped(Stream<?> elements) {
        return elements.filter(element -> !(element instanceof SkippableRegistration skippable && skippable.axonos_recipes$isSkipped()));
    }
}
