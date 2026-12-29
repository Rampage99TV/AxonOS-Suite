package it.axonos.stages;

import it.axonos.stages.server.RecipeLinks;
import org.jetbrains.annotations.Nullable;


public interface LockableIngredient {

    @Nullable
    RecipeLinks.Link axonos_stages$getLink();

    void axonos_stages$setLink(@Nullable RecipeLinks.Link link);
}
