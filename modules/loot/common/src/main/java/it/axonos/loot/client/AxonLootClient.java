package it.axonos.loot.client;

import com.google.gson.JsonParseException;
import it.axonos.core.config.AxonConfigManager;
import it.axonos.core.network.AxonNetwork;
import it.axonos.loot.AxonLootCommon;
import it.axonos.loot.client.gui.LootEditorScreen;
import it.axonos.loot.model.LootEditDefinition;
import it.axonos.loot.network.LootCatalogPayload;
import it.axonos.loot.network.LootResultPayload;
import it.axonos.loot.network.RequestTableDetailPayload;
import it.axonos.loot.network.SaveLootEditPayload;
import it.axonos.loot.network.TableDetailPayload;
import it.axonos.loot.sim.LootTableView;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;


public final class AxonLootClient {


    public record TableDetail(String tableId, LootTableView original, @Nullable LootEditDefinition edit, boolean disabled,
                              String filePath) {
    }

    private static List<LootCatalogPayload.Row> catalog = List.of();
    private static final Map<String, TableDetail> DETAILS = new HashMap<>();
    @Nullable
    private static Consumer<String> opener;

    private AxonLootClient() {
    }


    public static void init() {
        setOpener(focus -> Minecraft.getInstance().setScreen(new LootEditorScreen(Minecraft.getInstance().screen, focus)));
        AxonNetwork.setClientHandler(LootCatalogPayload.TYPE, AxonLootClient::onCatalog);
        AxonNetwork.setClientHandler(TableDetailPayload.TYPE, AxonLootClient::onDetail);
        AxonNetwork.setClientHandler(LootResultPayload.TYPE, payload -> {
            if (listener() instanceof LootClientListener screen) {
                screen.onResult(payload.tableId(), payload.success(), payload.message());
            } else if (Minecraft.getInstance().player != null) {
                Minecraft.getInstance().player.displayClientMessage(Component.literal("AxonOS Loot: " + payload.message()), false);
            }
        });
    }


    public static void setOpener(Consumer<String> editorOpener) {
        opener = editorOpener;
    }

    public static List<LootCatalogPayload.Row> catalog() {
        return catalog;
    }

    @Nullable
    public static TableDetail detail(String tableId) {
        return DETAILS.get(tableId);
    }

    public static void forgetDetails() {
        DETAILS.clear();
    }

    public static void requestDetail(String tableId) {
        AxonNetwork.sendToServer(new RequestTableDetailPayload(tableId));
    }

    public static void save(LootEditDefinition edit) {
        AxonNetwork.sendToServer(new SaveLootEditPayload(SaveLootEditPayload.Action.SAVE, edit.targetTable,
            AxonConfigManager.GSON.toJson(edit)));
    }

    public static void send(SaveLootEditPayload.Action action, String tableId) {
        AxonNetwork.sendToServer(new SaveLootEditPayload(action, tableId, ""));
    }

    @Nullable
    private static Object listener() {
        return Minecraft.getInstance().screen;
    }

    private static void onCatalog(LootCatalogPayload payload) {
        catalog = List.copyOf(payload.rows());
        if (payload.open()) {
            DETAILS.clear();
            if (opener != null) {
                opener.accept(payload.focus());
            } else if (Minecraft.getInstance().player != null) {
                Minecraft.getInstance().player.displayClientMessage(
                    Component.literal("AxonOS Loot: " + catalog.size() + " loot tables received."), false);
            }
        } else if (listener() instanceof LootClientListener screen) {
            screen.onCatalog();
        }
    }

    private static void onDetail(TableDetailPayload payload) {
        try {
            LootTableView view = AxonConfigManager.GSON.fromJson(payload.viewJson(), LootTableView.class);
            LootEditDefinition edit = payload.editJson().isEmpty() ? null
                : AxonConfigManager.GSON.fromJson(payload.editJson(), LootEditDefinition.class);
            DETAILS.put(payload.tableId(), new TableDetail(payload.tableId(), view, edit, payload.disabled(), payload.filePath()));
        } catch (JsonParseException | IllegalStateException e) {
            AxonLootCommon.LOGGER.error("Bad loot table detail for {}", payload.tableId(), e);
            return;
        }
        if (listener() instanceof LootClientListener screen) {
            screen.onTableDetail(payload.tableId());
        }
    }
}
