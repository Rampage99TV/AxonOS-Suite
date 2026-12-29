package it.axonos.stages.fabric;

import it.axonos.stages.AxonStagesCommon;
import it.axonos.stages.client.ClientStages;
import it.axonos.stages.server.ServerStages;
import it.axonos.stages.server.StagesCommand;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.Set;


public final class AxonStagesFabric implements ModInitializer {

    private static final Set<Identifier> NOT_SYNCED = Set.of(Identifier.fromNamespaceAndPath("create", "sequenced_assembly"));

    @Override
    public void onInitialize() {
        AxonStagesCommon.init();
        BuiltInRegistries.RECIPE_SERIALIZER.entrySet().forEach(entry -> syncRecipes(entry.getKey().identifier(), entry.getValue()));
        RegistryEntryAddedCallback.event(BuiltInRegistries.RECIPE_SERIALIZER).register((rawId, id, serializer) -> syncRecipes(id, serializer));
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> StagesCommand.register(dispatcher));
        ServerLifecycleEvents.SERVER_STARTING.register(ServerStages::start);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ServerStages.stop());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ServerStages.sync(handler.player, false));
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> {
            ServerStages.relink();
            ClientStages.index().clearCache();
        });
    }

    private static void syncRecipes(Identifier id, RecipeSerializer<?> serializer) {
        if (!NOT_SYNCED.contains(id)) {
            RecipeSynchronization.synchronizeRecipeSerializer(serializer);
        }
    }
}
