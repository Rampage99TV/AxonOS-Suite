package it.axonos.recipes.fabric;

import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeSerializer;
import it.axonos.recipes.AxonRecipesCommon;
import it.axonos.recipes.server.RecipesCommand;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import java.util.Set;

 
public final class AxonRecipesFabric implements ModInitializer {

    private static final Set<Identifier> NOT_SYNCED = Set.of(Identifier.fromNamespaceAndPath("create", "sequenced_assembly"));

    @Override
    public void onInitialize() {
        AxonRecipesCommon.init();
        BuiltInRegistries.RECIPE_SERIALIZER.entrySet().forEach(entry -> syncRecipes(entry.getKey().identifier(), entry.getValue()));
        RegistryEntryAddedCallback.event(BuiltInRegistries.RECIPE_SERIALIZER).register((rawId, id, serializer) -> syncRecipes(id, serializer));
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> RecipesCommand.register(dispatcher));
    }

    private static void syncRecipes(Identifier id, RecipeSerializer<?> serializer) {
        if (!NOT_SYNCED.contains(id)) {
            RecipeSynchronization.synchronizeRecipeSerializer(serializer);
        }
    }
}
