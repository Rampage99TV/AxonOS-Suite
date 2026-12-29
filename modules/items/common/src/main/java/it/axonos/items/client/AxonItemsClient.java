package it.axonos.items.client;

import it.axonos.core.network.AxonNetwork;
import it.axonos.core.util.AxonRegistryHelper;
import it.axonos.items.AxonItemsCommon;
import it.axonos.items.DisabledItems;
import it.axonos.items.client.gui.ItemsScreen;
import it.axonos.items.client.viewer.ItemViewers;
import it.axonos.items.mixin.CreativeModeTabsAccessor;
import it.axonos.items.network.ItemsEditPayload;
import it.axonos.items.network.ItemsMessagePayload;
import it.axonos.items.network.ItemsSyncPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Set;


public final class AxonItemsClient {

    private static final SystemToast.SystemToastId TOAST = new SystemToast.SystemToastId();

    private AxonItemsClient() {
    }

    public static void init() {
        AxonNetwork.setClientHandler(ItemsSyncPayload.TYPE, AxonItemsClient::onSync);
        AxonNetwork.setClientHandler(ItemsMessagePayload.TYPE, AxonItemsClient::onMessage);
    }

    public static boolean canEdit() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && minecraft.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    public static void send(ItemsEditPayload.Action action, String target, boolean value) {
        AxonNetwork.sendToServer(new ItemsEditPayload(action, target, value));
    }

    public static boolean onClick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.screen() == null || minecraft.gui.overlay() != null || !minecraft.hasAltDown() || !canEdit()) {
            return false;
        }
        ItemStack stack = ItemViewers.hovered(minecraft.gui.screen());
        if (stack.isEmpty()) {
            return false;
        }
        boolean enable = DisabledItems.contains(stack);
        send(ItemsEditPayload.Action.SET_ENABLED, AxonRegistryHelper.itemId(stack.getItem()).toString(), enable);
        Component name = stack.getItem().getName(stack);
        SystemToast.addOrUpdate(minecraft.gui.toastManager(), TOAST,
            enable ? Component.translatable("axonos_items.toast.enabled", name) : Component.translatable("axonos_items.toast.disabled", name),
            Component.translatable("axonos_items.toast.undo"));
        return true;
    }

    public static void addTooltip(ItemStack stack, List<Component> lines) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.screen() == null || minecraft.player == null || !minecraft.player.isCreative() || !canEdit()) {
            return;
        }
        ItemStack hovered = ItemViewers.hovered(minecraft.gui.screen());
        if (!hovered.isEmpty() && hovered.is(stack.getItem())) {
            lines.add(Component.translatable(DisabledItems.contains(stack) ? "axonos_items.hint.enable" : "axonos_items.hint").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private static void onSync(ItemsSyncPayload payload) {
        ClientItems.set(payload.rules(), payload.deleteOwned());
        Set<Item> before = DisabledItems.client();
        DisabledItems.setClient(payload.disabled().stream().map(Item::byId).toList());
        if (!before.equals(DisabledItems.client())) {
            rebuildCreativeTabs();
            ItemViewers.refresh();
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.screen() instanceof ItemsClientListener listener) {
            if (payload.open()) {
                listener.focus(payload.focus());
            }
            listener.onItemsChanged();
        } else if (payload.open()) {
            minecraft.gui.setScreen(new ItemsScreen(minecraft.gui.screen() instanceof ChatScreen ? null : minecraft.gui.screen(), payload.focus()));
        }
    }

    private static void rebuildCreativeTabs() {
        CreativeModeTab.ItemDisplayParameters shown = CreativeModeTabsAccessor.axonos_items$getCachedParameters();
        if (shown != null) {
            CreativeModeTabsAccessor.axonos_items$setCachedParameters(
                new CreativeModeTab.ItemDisplayParameters(FeatureFlagSet.of(), shown.hasPermissions(), shown.holders()));
        }
    }

    private static void onMessage(ItemsMessagePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.screen() instanceof ItemsClientListener listener) {
            listener.onItemsMessage(payload.message());
        } else if (!payload.success()) {
            AxonItemsCommon.LOGGER.warn("{}", payload.message());
            if (minecraft.player != null) {
                minecraft.player.sendSystemMessage(Component.literal(payload.message()).withStyle(ChatFormatting.RED));
            }
        }
    }
}
