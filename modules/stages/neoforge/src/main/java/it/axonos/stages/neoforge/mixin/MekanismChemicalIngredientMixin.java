package it.axonos.stages.neoforge.mixin;

import it.axonos.stages.LockableIngredient;
import it.axonos.stages.server.RecipeGuard;
import it.axonos.stages.server.RecipeLinks;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Pseudo
@Mixin(targets = "mekanism.api.recipes.ingredients.ChemicalStackIngredient", remap = false)
public abstract class MekanismChemicalIngredientMixin implements LockableIngredient {

    @Unique
    @Nullable
    private RecipeLinks.Link axonos_stages$link;

    @Override
    @Nullable
    public RecipeLinks.Link axonos_stages$getLink() {
        return this.axonos_stages$link;
    }

    @Override
    public void axonos_stages$setLink(@Nullable RecipeLinks.Link link) {
        this.axonos_stages$link = link;
    }

    @Inject(method = {"test(Lmekanism/api/chemical/ChemicalStack;)Z", "testType(Lmekanism/api/chemical/ChemicalStack;)Z"},
        at = @At("HEAD"), cancellable = true, require = 0)
    private void axonos_stages$checkStage(CallbackInfoReturnable<Boolean> cir) {
        if (RecipeGuard.refuses(this, null)) {
            cir.setReturnValue(false);
        }
    }
}
