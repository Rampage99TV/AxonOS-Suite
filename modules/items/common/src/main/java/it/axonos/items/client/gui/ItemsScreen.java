package it.axonos.items.client.gui;

import it.axonos.core.client.gui.AxonButton;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonScreen;
import it.axonos.core.client.gui.AxonScrollList;
import it.axonos.core.client.gui.AxonSearchBox;
import it.axonos.core.client.gui.AxonTabBar;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.items.client.AxonItemsClient;
import it.axonos.items.client.ClientItems;
import it.axonos.items.client.ItemsClientListener;
import it.axonos.items.network.ItemsEditPayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;


public final class ItemsScreen extends AxonScreen implements ItemsClientListener {

    private static final int ROW = 24;
    private static final int GAP = AxonTheme.GRID;
    private static final int PAD = AxonTheme.GRID * 2;
    private static final int MAX_WIDTH = 440;

    private ItemsEntries.Tab tab = ItemsEntries.Tab.ITEMS;
    private String query;
    private double scroll;
    private int captionY;
    private List<ItemsEntries.Entry> entries = List.of();
    @Nullable
    private AxonScrollList<ItemsEntries.Entry> list;

    public ItemsScreen(@Nullable Screen parent, String focus) {
        super(Component.literal("Items"), AxonTheme.ACCENT_CORE, parent);
        focus(focus);
    }

    private int panelWidth() {
        return Math.min(MAX_WIDTH, width - 2 * PAD);
    }

    private int panelX() {
        return (width - panelWidth()) / 2;
    }

    @Override
    protected void initContent() {
        AxonSearchBox search = new AxonSearchBox(font, headerCenterLeft(), headerControlY(),
            Math.min(240, headerCenterRight() - headerCenterLeft()), Component.literal("Search, @mod"));
        search.setValue(query);
        search.onQueryChanged(value -> {
            query = value;
            scroll = 0;
            filter();
        });
        addRenderableWidget(search);

        int y = contentY() + PAD;
        AxonTabBar tabs = new AxonTabBar(panelX(), y, panelWidth(), AxonTheme.CONTROL_HEIGHT, accentColor);
        for (ItemsEntries.Tab shown : ItemsEntries.Tab.values()) {
            Component label = Component.literal(shown.label);
            tabs.addTab(shown == ItemsEntries.Tab.DISABLED ? new AxonTabBar.Tab(label, ClientItems.rules().size()) : new AxonTabBar.Tab(label));
        }
        tabs.setSelected(tab.ordinal());
        tabs.onSelect(index -> {
            tab = ItemsEntries.Tab.values()[index];
            scroll = 0;
            rebuildWidgets();
        });
        addRenderableWidget(tabs);

        captionY = y + AxonTheme.CONTROL_HEIGHT + GAP;
        int top = captionY + AxonTheme.FONT_HEIGHT + GAP;
        AxonScrollList<ItemsEntries.Entry> rows = new AxonScrollList<>(panelX(), top, panelWidth(),
            Math.max(ROW, contentY() + contentHeight() - PAD - top), ROW, accentColor, this::renderRow);
        rows.onSelect(entry -> {
            rows.setSelected(null);
            toggle(entry);
        });
        list = null;
        entries = ItemsEntries.load(tab);
        list = addRenderableWidget(rows);
        filter();

        AxonButton owned = AxonButton.secondary(Component.literal("Delete owned: " + (ClientItems.deleteOwned() ? "on" : "off")),
            button -> switchDeleteOwned());
        owned.setTooltip(Tooltip.create(Component.literal(
            "When on, disabled items are deleted from the inventories of every player. This cannot be undone.")));
        addActionLeft(owned);
    }

    private void switchDeleteOwned() {
        if (ClientItems.deleteOwned()) {
            AxonItemsClient.send(ItemsEditPayload.Action.DELETE_OWNED, "", false);
            return;
        }
        minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
            minecraft.gui.setScreen(this);
            if (confirmed) {
                AxonItemsClient.send(ItemsEditPayload.Action.DELETE_OWNED, "", true);
            }
        }, Component.literal("Delete disabled items?"), Component.literal(
            "Every disabled item that players carry will be deleted. This cannot be undone.")));
    }

    private void filter() {
        if (list != null) {
            list.setItems(query.isBlank() ? entries : entries.stream().filter(entry -> entry.matches(query)).toList());
            list.setScroll(scroll);
        }
    }

    private void toggle(ItemsEntries.Entry entry) {
        if (tab == ItemsEntries.Tab.DISABLED) {
            AxonItemsClient.send(ItemsEditPayload.Action.REMOVE_RULE, entry.target(), true);
        } else {
            AxonItemsClient.send(ItemsEditPayload.Action.SET_ENABLED, entry.target(), !entry.enabled());
        }
    }

    private void renderRow(GuiGraphicsExtractor graphics, ItemsEntries.Entry entry, int x, int y, int w, int h, boolean hovered, boolean selected) {
        AxonDrawHelper.drawCheckbox(graphics, x + GAP, y + (h - AxonDrawHelper.CHECKBOX_SIZE) / 2, entry.enabled(), hovered);
        int iconX = x + GAP + AxonDrawHelper.CHECKBOX_SIZE + GAP;
        AxonDrawHelper.drawItem(graphics, entry.icon(), iconX, y + (h - 16) / 2);
        int textX = iconX + 16 + PAD;
        int textWidth = x + w - GAP - textX;
        int color = entry.enabled() ? AxonTheme.TEXT_PRIMARY : AxonTheme.TEXT_SECONDARY;
        if (entry.detail().isEmpty()) {
            AxonDrawHelper.drawText(graphics, font, AxonDrawHelper.ellipsize(font, entry.name(), textWidth), textX,
                y + (h - AxonTheme.FONT_HEIGHT) / 2, color);
            return;
        }
        AxonDrawHelper.drawText(graphics, font, AxonDrawHelper.ellipsize(font, entry.name(), textWidth), textX, y + 3, color);
        AxonDrawHelper.drawText(graphics, font, AxonDrawHelper.ellipsize(font, entry.detail(), textWidth), textX, y + 13,
            entry.missing() ? AxonTheme.STATUS_WARN : AxonTheme.TEXT_SECONDARY);
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (list == null) {
            return;
        }
        scroll = list.getScroll();
        String caption = tab == ItemsEntries.Tab.DISABLED ? "Click a row to remove it from this list" : "Untick what you want out of the game";
        AxonDrawHelper.drawFittedText(graphics, font, caption, panelX(), captionY, panelWidth(), AxonTheme.TEXT_SECONDARY, mouseX, mouseY);
        if (list.getItems().isEmpty()) {
            String empty = !query.isBlank() ? "No results" : tab == ItemsEntries.Tab.DISABLED ? "Nothing is disabled" : "Nothing to show";
            AxonDrawHelper.drawCenteredText(graphics, font, empty, width / 2, list.getY() + PAD, AxonTheme.TEXT_PRIMARY);
        }
    }

    @Override
    protected String historyModule() {
        return "items";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onItemsChanged() {
        rebuildWidgets();
    }

    @Override
    public void onItemsMessage(String message) {
        setStatusHint(Component.literal(message));
    }

    @Override
    public void focus(String item) {
        query = item;
        tab = ItemsEntries.tabOf(item);
        scroll = 0;
    }
}
