package it.axonos.recipes.mixin;

import it.axonos.recipes.server.RecipeInjector;
import net.minecraft.core.registries.Registries;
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
public abstract class RecipeFilesMixin {

    private static final String AXONOS_RECIPE_DIR = Registries.elementsDirPath(Registries.RECIPE);

    @Inject(method = "listMatchingResources", at = @At("RETURN"))
    private void axonos_recipes$addCustomRecipes(ResourceManager manager, CallbackInfoReturnable<Map<Identifier, Resource>> cir) {
        FileToIdConverter self = (FileToIdConverter) (Object) this;
        if (AXONOS_RECIPE_DIR.equals(self.prefix()) && ".json".equals(self.extension())) {
            Map<Identifier, Resource> files = cir.getReturnValue();
            Map<Identifier, Resource> changed = RecipeInjector.applyToFiles(self, files);
            if (!changed.isEmpty()) {
                files.putAll(changed);
            }
        }
    }
}
