package it.axonos.unify.mixin;

import it.axonos.unify.server.RecipeUnifier;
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


@Mixin(FileToIdConverter.class)
public abstract class RecipeFilesMixin {

    @Inject(method = "listMatchingResources", at = @At("RETURN"))
    private void axonos_unify$unifyRecipes(ResourceManager manager, CallbackInfoReturnable<Map<Identifier, Resource>> cir) {
        FileToIdConverter self = (FileToIdConverter) (Object) this;
        if (Registries.elementsDirPath(Registries.RECIPE).equals(self.prefix()) && ".json".equals(self.extension())) {
            Map<Identifier, Resource> files = cir.getReturnValue();
            Map<Identifier, Resource> changed = RecipeUnifier.applyToFiles(self, files);
            if (!changed.isEmpty()) {
                files.putAll(changed);
            }
        }
    }
}
