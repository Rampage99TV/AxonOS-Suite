package it.axonos.stages;

import it.axonos.stages.client.ClientStages;
import it.axonos.stages.model.StageDefinition;
import it.axonos.stages.model.StageIndex;
import it.axonos.stages.server.ServerStages;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.List;


public final class StageLocks {

    private StageLocks() {
    }

    public static boolean isExempt(Player player) {
        return player.isCreative() || player.isSpectator();
    }

    public static StageIndex index(Player player) {
        return player.level().isClientSide ? ClientStages.index() : ServerStages.index();
    }

    public static boolean has(Player player, StageDefinition stage) {
        return player.level().isClientSide ? ClientStages.has(stage.id) : ServerStages.has(player.getUUID(), stage);
    }

    @Nullable
    public static StageDefinition missing(Player player, List<StageDefinition> stages) {
        if (stages.isEmpty() || isExempt(player)) {
            return null;
        }
        for (StageDefinition stage : stages) {
            if (!has(player, stage)) {
                return stage;
            }
        }
        return null;
    }

    @Nullable
    public static StageDefinition item(Player player, ItemStack stack) {
        return missing(player, index(player).item(stack));
    }

    @Nullable
    public static StageDefinition block(Player player, Block block) {
        return missing(player, index(player).block(block));
    }

    @Nullable
    public static StageDefinition recipe(Player player, RecipeHolder<?> recipe) {
        return missing(player, index(player).recipe(recipe, player.level().registryAccess()));
    }

    @Nullable
    public static StageDefinition dimension(Player player, ResourceLocation dimension) {
        return missing(player, index(player).dimension(dimension));
    }

    public static boolean deny(Player player, @Nullable StageDefinition stage) {
        if (stage == null) {
            return false;
        }
        if (player instanceof ServerPlayer) {
            player.displayClientMessage(requirement(stage), true);
        }
        return true;
    }

    public static Component requirement(StageDefinition stage) {
        return Component.translatable("axonos_stages.requires", stage.displayName());
    }
}
