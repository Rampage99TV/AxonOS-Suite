package it.axonos.recipes.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

 
public final class ClientRecipes {

    private static Supplier<Collection<RecipeHolder<?>>> syncedSource = List::of;

    private ClientRecipes() {
    }

     
    public static void setSyncedSource(Supplier<Collection<RecipeHolder<?>>> source) {
        syncedSource = source;
    }

     
    public static Collection<RecipeHolder<?>> all() {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null) {
            return server.getRecipeManager().getRecipes();
        }
        Collection<RecipeHolder<?>> synced = syncedSource.get();
        return synced == null ? List.of() : synced;
    }

     
    public static Optional<RecipeHolder<?>> byId(@Nullable Identifier id) {
        if (id == null) {
            return Optional.empty();
        }
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null) {
            return server.getRecipeManager().byKey(key(id));
        }
        for (RecipeHolder<?> holder : all()) {
            if (holder.id().identifier().equals(id)) {
                return Optional.of(holder);
            }
        }
        return Optional.empty();
    }

     
    public static ResourceKey<Recipe<?>> key(Identifier id) {
        return ResourceKey.create(Registries.RECIPE, id);
    }
}
