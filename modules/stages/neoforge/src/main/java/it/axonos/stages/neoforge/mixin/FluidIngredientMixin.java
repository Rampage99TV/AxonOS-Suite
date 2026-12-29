package it.axonos.stages.neoforge.mixin;

import it.axonos.stages.LockableIngredient;
import it.axonos.stages.server.RecipeLinks;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;


@Mixin(value = FluidIngredient.class, remap = false)
public abstract class FluidIngredientMixin implements LockableIngredient {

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
        this.axonos_stages$link = (Object) this == FluidIngredient.empty() ? null : link;
    }
}
