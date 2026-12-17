package it.axonos.recipes.client.preview;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;


public interface PreviewProvider {


    String name();


    boolean supportsLive();


    @Nullable
    RecipePreview create(ResourceLocation id, @Nullable RecipeHolder<?> live);


    default void invalidate() {
    }
}
