package it.axonos.loot.server;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import it.axonos.core.config.AxonConfigManager;
import it.axonos.core.history.AxonHistory;
import it.axonos.core.history.HistoryBook;
import it.axonos.core.history.HistoryNote;
import it.axonos.core.platform.Services;
import it.axonos.loot.AxonLootCommon;
import it.axonos.loot.model.LootEditDefinition;
import it.axonos.loot.model.LootEditMode;
import it.axonos.loot.network.LootCatalogPayload;
import it.axonos.loot.network.LootResultPayload;
import it.axonos.loot.network.RequestTableDetailPayload;
import it.axonos.loot.network.SaveLootEditPayload;
import it.axonos.loot.network.TableDetailPayload;
import it.axonos.loot.platform.LootServices;
import it.axonos.loot.runtime.LootTableTransformer;
import it.axonos.loot.sim.LootTableInspector;
import it.axonos.loot.sim.LootTableView;
import it.axonos.loot.storage.LootStorageManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;


public final class LootServerHandler {

    private LootServerHandler() {
    }


    public static boolean openEditor(ServerPlayer player, String focus) {
        if (!LootServices.PLATFORM.sendToPlayer(player, catalog(player.server, true, focus))) {
            player.sendSystemMessage(Component.literal("AxonOS Loot is not installed on your client."));
            return false;
        }
        return true;
    }

    public static LootCatalogPayload catalog(MinecraftServer server, boolean open, String focus) {
        LootStorageManager.Snapshot saved = LootStorageManager.readNow();
        List<LootCatalogPayload.Row> rows = new ArrayList<>();
        for (ResourceLocation id : editableIds(server, saved)) {
            int flags = 0;
            LootEditDefinition edit = saved.edit(id);
            if (edit != null) {
                flags |= edit.mode() == LootEditMode.OVERRIDE ? LootCatalogPayload.FLAG_OVERRIDE : LootCatalogPayload.FLAG_MODIFIED;
            }
            if (saved.isDisabled(id)) {
                flags |= LootCatalogPayload.FLAG_DISABLED;
            }
            rows.add(new LootCatalogPayload.Row(id.toString(), flags));
        }
        return new LootCatalogPayload(open, focus, rows);
    }

    private static Set<ResourceLocation> editableIds(MinecraftServer server, LootStorageManager.Snapshot saved) {
        Set<ResourceLocation> ids = new TreeSet<>(LootTableInspector.tableIds(server));
        saved.edits().keySet().forEach(id -> ids.add(ResourceLocation.parse(id)));
        saved.disabled().forEach(id -> ids.add(ResourceLocation.parse(id)));
        return ids;
    }

    public static void onRequestDetail(RequestTableDetailPayload payload, ServerPlayer player) {
        if (!LootPermissions.canEdit(player)) {
            return;
        }
        ResourceLocation id = ResourceLocation.tryParse(payload.tableId());
        if (id == null || !editableIds(player.server, LootStorageManager.readNow()).contains(id)) {
            LootServices.PLATFORM.sendToPlayer(player, new LootResultPayload(payload.tableId(), false, "Unknown loot table"));
            return;
        }
        LootServices.PLATFORM.sendToPlayer(player, detail(player.server, id));
    }

    public static TableDetailPayload detail(MinecraftServer server, ResourceLocation id) {
        LootStorageManager.Snapshot saved = LootStorageManager.readNow();
        LootEditDefinition edit = saved.edit(id);
        boolean disabled = saved.isDisabled(id);

        Optional<JsonObject> original = edit != null || disabled ? LootTableTransformer.original(id) : Optional.empty();
        LootTableView view = original.map(json -> LootTableInspector.inspectJson(id, json))
            .orElseGet(() -> LootTableInspector.inspect(server, id));
        String viewJson = AxonConfigManager.GSON.toJson(view);
        String editJson = edit == null ? "" : AxonConfigManager.GSON.toJson(edit);
        if (viewJson.length() > TableDetailPayload.MAX_JSON_LENGTH) {
            viewJson = AxonConfigManager.GSON.toJson(new LootTableView(view.id(), view.category(), List.of()));
        }
        LootEditMode mode = edit == null ? LootEditMode.MODIFY : edit.mode();
        return new TableDetailPayload(id.toString(), viewJson, editJson, disabled, relative(LootStorageManager.editFile(id, mode)));
    }

    public static void onSave(SaveLootEditPayload payload, ServerPlayer player) {
        if (!LootPermissions.canEdit(player)) {
            AxonLootCommon.LOGGER.warn("{} tried to edit loot table {} without permission", player.getGameProfile().getName(), payload.tableId());
            return;
        }
        ResourceLocation id = ResourceLocation.tryParse(payload.tableId());
        if (id == null) {
            reply(player, payload.tableId(), false, "Invalid loot table id");
            return;
        }
        String done;
        try {
            switch (payload.action()) {
                case SAVE -> {
                    LootEditDefinition edit = AxonConfigManager.GSON.fromJson(payload.editJson(), LootEditDefinition.class);
                    if (edit == null) {
                        reply(player, payload.tableId(), false, "Empty edit");
                        return;
                    }
                    edit.targetTable = id.toString();
                    List<String> problems = edit.validate();
                    if (!problems.isEmpty()) {
                        reply(player, payload.tableId(), false, "Not saved: " + problems.get(0));
                        return;
                    }
                    track(player, HistoryNote.Action.SAVED, id, () -> LootStorageManager.save(edit));
                    done = "Saved " + relative(LootStorageManager.editFile(id, edit.mode()));
                }
                case RESET -> {
                    track(player, HistoryNote.Action.RESET, id, () -> LootStorageManager.delete(id));
                    done = "Reset to the original table";
                }
                case DISABLE -> {
                    track(player, HistoryNote.Action.DISABLED, id, () -> LootStorageManager.setDisabled(id, true));
                    done = "Table disabled";
                }
                case ENABLE -> {
                    track(player, HistoryNote.Action.ENABLED, id, () -> LootStorageManager.setDisabled(id, false));
                    done = "Table enabled";
                }
                default -> throw new IllegalStateException();
            }
        } catch (IOException | JsonParseException | IllegalStateException e) {
            AxonLootCommon.LOGGER.error("Could not apply loot editor action {} on {}", payload.action(), id, e);
            reply(player, payload.tableId(), false, "Not saved: " + e.getMessage());
            return;
        }
        AxonLootCommon.LOGGER.info("{}: {} by {} ({})", AxonLootCommon.MOD_NAME, payload.action(), player.getGameProfile().getName(), id);
        MinecraftServer server = player.server;
        boolean started = LootServices.PLATFORM.reloadServer(server, error -> {
            ServerPlayer target = server.getPlayerList().getPlayer(player.getUUID());
            if (target == null) {
                return;
            }
            reply(target, id.toString(), error == null, error == null ? done + " - reloaded" : done + ", but the reload failed (see the server log)");
            LootServices.PLATFORM.sendToPlayer(target, catalog(server, false, ""));
            LootServices.PLATFORM.sendToPlayer(target, detail(server, id));
        });
        if (!started) {
            reply(player, id.toString(), true, done + " - a reload is already running, it applies on the next one");
        }
    }

    private static void track(ServerPlayer player, HistoryNote.Action action, ResourceLocation table, HistoryBook.Edit edit) throws IOException {
        AxonHistory.track(AxonLootCommon.CONFIG_NAME, player, HistoryNote.of(action, table.toString(), "minecraft:chest"), edit);
    }

    private static void reply(ServerPlayer player, String tableId, boolean success, String message) {
        LootServices.PLATFORM.sendToPlayer(player, new LootResultPayload(tableId, success, message));
    }


    private static String relative(Path file) {
        Path config = Services.PLATFORM.getConfigDir().toAbsolutePath().normalize();
        Path absolute = file.toAbsolutePath().normalize();
        String path = absolute.startsWith(config) ? "config/" + config.relativize(absolute) : absolute.toString();
        return path.replace('\\', '/');
    }
}
