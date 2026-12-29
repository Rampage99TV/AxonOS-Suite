package it.axonos.items.server;

import it.axonos.core.history.AxonHistory;
import it.axonos.core.network.AxonNetwork;
import it.axonos.items.AxonItemsCommon;
import it.axonos.items.model.ItemSelector;
import it.axonos.items.network.ItemsEditPayload;
import it.axonos.items.network.ItemsMessagePayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.Permissions;

import java.io.IOException;


public final class ItemsServerHandler {

    public static final Permission PERMISSION = Permissions.COMMANDS_GAMEMASTER;

    private ItemsServerHandler() {
    }

    public static boolean canEdit(ServerPlayer player) {
        return player.permissions().hasPermission(PERMISSION);
    }

    public static void onEdit(ItemsEditPayload payload, ServerPlayer player) {
        if (!canEdit(player)) {
            reply(player, false, "You need operator permission to edit items");
            return;
        }
        ItemSelector target = ItemSelector.parse(payload.target());
        if (target == null && payload.action() != ItemsEditPayload.Action.DELETE_OWNED) {
            reply(player, false, "Unknown item: " + payload.target());
            return;
        }
        try {
            boolean options = payload.action() == ItemsEditPayload.Action.DELETE_OWNED;
            boolean enabled = payload.action() == ItemsEditPayload.Action.REMOVE_RULE ? !target.negated() : payload.value();
            AxonHistory.track(ItemsHistory.MODULE, player, ItemsHistory.note(options ? null : target, enabled), () -> {
                switch (payload.action()) {
                    case SET_ENABLED -> ServerItems.setEnabled(target.positive(), payload.value());
                    case REMOVE_RULE -> ServerItems.removeRule(target.toString());
                    case DELETE_OWNED -> ServerItems.setDeleteOwned(payload.value());
                }
            });
            reply(player, true, switch (payload.action()) {
                case SET_ENABLED -> (payload.value() ? "Enabled " : "Disabled ") + target.positive();
                case REMOVE_RULE -> "Removed " + target;
                case DELETE_OWNED -> payload.value() ? "Disabled items are deleted from inventories" : "Disabled items stay in inventories";
            });
        } catch (IOException | RuntimeException e) {
            AxonItemsCommon.LOGGER.error("Cannot apply {} to {}", payload.action(), payload.target(), e);
            reply(player, false, "Not saved, see the server log");
        }
    }

    public static void reply(ServerPlayer player, boolean success, String message) {
        if (AxonNetwork.canSendToPlayer(player, ItemsMessagePayload.TYPE)) {
            AxonNetwork.sendToPlayer(player, new ItemsMessagePayload(success, message));
        }
    }
}
