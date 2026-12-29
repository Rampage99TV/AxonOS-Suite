package it.axonos.stages.client.viewer;

import it.axonos.stages.StageLocks;
import it.axonos.stages.client.AxonStagesClient;
import it.axonos.stages.client.ClientRecipes;
import it.axonos.stages.client.ClientStages;
import it.axonos.stages.client.gui.StageAssignScreen;
import it.axonos.stages.model.StageDefinition;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;


final class RecipeLocks {

    private RecipeLocks() {
    }

    record Shown(@Nullable RecipeHolder<?> recipe, String machineMod) {

        List<StageDefinition> missing() {
            List<StageDefinition> stages = recipe == null
                ? ClientStages.index().lockedMachines().getOrDefault(machineMod, List.of())
                : ClientRecipes.stages(recipe, machineMod);
            return stages.stream().filter(stage -> !ClientStages.has(stage.id)).toList();
        }

        boolean canAssign() {
            return recipe != null && AxonStagesClient.canEdit();
        }

        boolean isVisible() {
            return canAssign() || !missing().isEmpty();
        }
    }

    static Shown of(@Nullable Object shown, @Nullable ResourceLocation id, ResourceLocation category) {
        return new Shown(ClientRecipes.find(shown, id).orElse(null), category.getNamespace());
    }

    static List<Component> tooltip(List<StageDefinition> missing, boolean assignable) {
        List<Component> lines = new ArrayList<>();
        if (missing.isEmpty()) {
            lines.add(Component.translatable("axonos_stages.viewer.assign"));
        } else {
            lines.add(Component.translatable("axonos_stages.viewer.locked"));
            missing.forEach(stage -> lines.add(StageLocks.requirement(stage).copy().withStyle(ChatFormatting.RED)));
        }
        if (assignable) {
            lines.add(Component.translatable("axonos_stages.viewer.click").withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    static void open(Shown shown, @Nullable Screen parent) {
        RecipeHolder<?> recipe = shown.recipe();
        if (recipe != null) {
            Minecraft.getInstance().execute(() ->
                Minecraft.getInstance().setScreen(new StageAssignScreen(parent, recipe, shown.machineMod())));
        }
    }
}
