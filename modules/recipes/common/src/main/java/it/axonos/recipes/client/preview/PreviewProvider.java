package it.axonos.recipes.client.preview;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

 
public interface PreviewProvider {

     
    String name();

     
    boolean supportsLive();

     
    @Nullable
    RecipePreview create(Identifier id, @Nullable RecipeHolder<?> live);

     
    default void invalidate() {
    }
}
