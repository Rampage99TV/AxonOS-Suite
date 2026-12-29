package it.axonos.stages.client;

import it.axonos.core.network.AxonNetwork;
import it.axonos.stages.AxonStagesCommon;
import it.axonos.stages.StageLocks;
import it.axonos.stages.client.gui.StageEditorScreen;
import it.axonos.stages.client.gui.StageToast;
import it.axonos.stages.model.StageDefinition;
import it.axonos.stages.model.StageIndex;
import it.axonos.stages.network.StageEditPayload;
import it.axonos.stages.network.StageProgressPayload;
import it.axonos.stages.network.StageResultPayload;
import it.axonos.stages.network.StageSyncPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;


public final class AxonStagesClient {

    private AxonStagesClient() {
    }

    public static void init() {
        AxonNetwork.setClientHandler(StageSyncPayload.TYPE, AxonStagesClient::onSync);
        AxonNetwork.setClientHandler(StageProgressPayload.TYPE, AxonStagesClient::onProgress);
        AxonNetwork.setClientHandler(StageResultPayload.TYPE, payload -> {
            if (Minecraft.getInstance().gui.screen() instanceof StageClientListener listener) {
                listener.onStageResult(payload.success(), payload.stageId(), payload.message());
            }
        });
    }

    public static boolean canEdit() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && minecraft.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    public static void send(StageEditPayload.Action action, String stageId, String data) {
        AxonNetwork.sendToServer(new StageEditPayload(action, stageId, data));
    }

    public static void addTooltip(ItemStack stack, List<Component> lines) {
        Player player = Minecraft.getInstance().player;
        if (player == null || stack.isEmpty()) {
            return;
        }
        Set<StageDefinition> missing = new LinkedHashSet<>();
        addMissing(ClientStages.index().item(stack), missing);
        if (stack.getItem() instanceof BlockItem blockItem) {
            addMissing(ClientStages.index().block(blockItem.getBlock()), missing);
        }
        for (StageDefinition stage : missing) {
            lines.add(StageLocks.requirement(stage).copy().withStyle(ChatFormatting.RED));
        }
    }

    private static void addMissing(List<StageDefinition> stages, Set<StageDefinition> into) {
        for (StageDefinition stage : stages) {
            if (!ClientStages.has(stage.id)) {
                into.add(stage);
            }
        }
    }

    private static void onSync(StageSyncPayload payload) {
        List<StageDefinition> stages = new ArrayList<>();
        for (String json : payload.definitions()) {
            try {
                stages.add(StageDefinition.fromJson(json));
            } catch (RuntimeException e) {
                AxonStagesCommon.LOGGER.warn("Ignoring malformed stage from the server: {}", e.getMessage());
            }
        }
        ClientStages.setDefinitions(new StageIndex(stages));
        ClientStages.setUnlocked(payload.unlocked());
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.screen() instanceof StageClientListener listener) {
            listener.onStagesChanged();
        } else if (payload.open()) {
            minecraft.gui.setScreen(StageEditorScreen.open(minecraft.gui.screen(), payload.focus()));
        }
    }

    private static void onProgress(StageProgressPayload payload) {
        ClientStages.setUnlocked(payload.unlocked());
        StageDefinition granted = ClientStages.index().stage(payload.granted());
        if (granted != null) {
            Minecraft.getInstance().gui.toastManager().addToast(new StageToast(granted));
        }
    }
}
