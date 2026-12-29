package it.axonos.recipes.mixin;

import it.axonos.recipes.server.RecipeInjector;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

 
@Mixin(value = FileToIdConverter.class, priority = 1100)
public abstract class FileToIdConverterMixin {

    @Inject(method = "listMatchingResources", at = @At("RETURN"))
    private void axonos_recipes$injectCustomRecipes(ResourceManager manager, CallbackInfoReturnable<Map<Identifier, Resource>> cir) {
        FileToIdConverter self = (FileToIdConverter) (Object) this;
        if (RecipeInjector.isRecipeLister(self)) {
            Map<Identifier, Resource> files = cir.getReturnValue();
            Map<Identifier, Resource> changed = RecipeInjector.applyToResources(self, files);
            if (!changed.isEmpty()) {
                files.putAll(changed);
            }
        }
    }
}
