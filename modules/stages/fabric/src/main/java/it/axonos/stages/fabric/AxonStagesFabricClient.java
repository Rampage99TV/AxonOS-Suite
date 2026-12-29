package it.axonos.stages.fabric;

import it.axonos.stages.client.AxonStagesClient;
import it.axonos.stages.client.ClientRecipes;
import it.axonos.stages.client.ClientStages;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.recipe.v1.sync.ClientRecipeSynchronizedEvent;
import net.fabricmc.fabric.api.recipe.v1.FabricRecipeAccess;
import net.minecraft.client.Minecraft;

import java.util.List;


public final class AxonStagesFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        AxonStagesClient.init();
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> AxonStagesClient.addTooltip(stack, lines));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientStages.clear());
        ClientRecipes.setSyncedSource(() -> {
            Minecraft minecraft = Minecraft.getInstance();
            return minecraft.level != null && minecraft.level.recipeAccess() instanceof FabricRecipeAccess access
                ? access.getSynchronizedRecipes().recipes() : List.of();
        });
        ClientRecipeSynchronizedEvent.EVENT.register((client, recipes) -> ClientRecipes.shareWithServer());
    }
}
