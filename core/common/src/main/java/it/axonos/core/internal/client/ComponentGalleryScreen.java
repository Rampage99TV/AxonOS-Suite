package it.axonos.core.internal.client;

import it.axonos.core.client.gui.AxonButton;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonScreen;
import it.axonos.core.client.gui.AxonScrollList;
import it.axonos.core.client.gui.AxonSearchBox;
import it.axonos.core.client.gui.AxonTabBar;
import it.axonos.core.client.gui.AxonTextArea;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.core.client.gui.AxonToggle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;


public final class ComponentGalleryScreen extends AxonScreen {

    private static final String[] PAGES = {"Buttons", "Inputs", "Tabs", "Lists", "Slots", "Text", "States", "Missing"};
    private static final int LABEL_WIDTH_WIDE = 120;
    private static final int LABEL_WIDTH_COMPACT = 72;
    private static final int ROW_GAP = AxonTheme.GRID;


    @FunctionalInterface
    private interface Sample {
        void draw(GuiGraphics graphics, int x, int y, int width, int height, int mouseX, int mouseY);
    }


    private record Row(String label, int height, @Nullable AbstractWidget widget, @Nullable Sample sample) {
    }

    private static int page;
    private final List<Row> rows = new ArrayList<>();
    private double scroll;

    public ComponentGalleryScreen() {
        super(Component.literal("Component gallery"), AxonTheme.ACCENT_CORE);
    }



    @Override
    protected void initContent() {
        rows.clear();



        int tabsX = isCompactMode() ? contentX() + AxonScreen.MARGIN : headerCenterLeft();
        int tabsY = isCompactMode() ? contentY() + AxonTheme.GRID : headerControlY();
        int tabsRight = isCompactMode() ? contentX() + contentWidth() - AxonScreen.MARGIN : headerCenterRight();
        AxonTabBar tabs = new AxonTabBar(tabsX, tabsY, Math.max(0, tabsRight - tabsX), accentColor);
        for (String name : PAGES) {
            tabs.addTab(new AxonTabBar.Tab(Component.literal(name)));
        }
        tabs.setSelected(page);
        tabs.onSelect(index -> {
            page = index;
            scroll = 0;
            rebuildWidgets();
        });
        addRenderableWidget(tabs);

        addActionRight(AxonButton.primary(Component.literal("Done"), accentColor, b -> onClose()));

        switch (PAGES[page]) {
            case "Buttons" -> buildButtons();
            case "Inputs" -> buildInputs();
            case "Tabs" -> buildTabs();
            case "Lists" -> buildLists();
            case "Slots" -> buildSlots();
            case "Text" -> buildText();
            case "States" -> buildStates();
            default -> buildMissing();
        }
        for (Row row : rows) {
            if (row.widget() != null) {
                addRenderableWidget(row.widget());
            }
        }
        scroll = Math.min(scroll, maxScroll());
        layoutRows();
    }

    private int labelWidth() {
        return isCompactMode() ? LABEL_WIDTH_COMPACT : LABEL_WIDTH_WIDE;
    }

    private int sampleX() {
        return contentX() + AxonScreen.MARGIN + labelWidth() + AxonTheme.GRID;
    }

    private int sampleWidth() {
        return Math.max(40, contentX() + contentWidth() - AxonScreen.MARGIN - sampleX());
    }

    private int totalHeight() {
        int total = AxonTheme.GRID * 2;
        for (Row row : rows) {
            total += row.height() + ROW_GAP;
        }
        return total;
    }

    private int maxScroll() {
        return Math.max(0, totalHeight() - rowsHeight());
    }


    private int rowsTop() {
        return contentY() + (isCompactMode() ? AxonTheme.CONTROL_HEIGHT + 2 * AxonTheme.GRID : 0);
    }

    private int rowsHeight() {
        return Math.max(0, contentY() + contentHeight() - rowsTop());
    }


    private void layoutRows() {
        int y = rowsTop() + AxonTheme.GRID * 2 - (int) scroll;
        for (Row row : rows) {
            AbstractWidget widget = row.widget();
            if (widget != null) {
                int widgetY = y + (row.height() - widget.getHeight()) / 2;
                if (widget instanceof AxonSearchBox box) {
                    box.setFrame(sampleX(), widgetY, Math.min(sampleWidth(), box.getFrameWidth()), box.getFrameHeight());
                } else {
                    widget.setPosition(sampleX(), widgetY);
                }
                widget.visible = widgetY >= rowsTop() && widgetY + widget.getHeight() <= rowsTop() + rowsHeight();
            }
            y += row.height() + ROW_GAP;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
            return true;
        }
        if (mouseY >= rowsTop() && mouseY < rowsTop() + rowsHeight() && maxScroll() > 0) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - scrollY * 16));
            layoutRows();
            return true;
        }
        return false;
    }



    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        setStatusHint(Component.literal("Scaled size " + width + "x" + height
            + (isCompactMode() ? ", compact layout" : ", wide layout")));

        AxonDrawHelper.enableScissor(graphics, contentX(), rowsTop(), contentWidth(), rowsHeight());
        int y = rowsTop() + AxonTheme.GRID * 2 - (int) scroll;
        int labelX = contentX() + AxonScreen.MARGIN;
        for (Row row : rows) {
            int textY = y + (Math.min(row.height(), AxonTheme.CONTROL_HEIGHT) - AxonTheme.FONT_HEIGHT) / 2;
            AxonDrawHelper.drawFittedText(graphics, font, row.label(), labelX, textY, labelWidth(),
                AxonTheme.TEXT_SECONDARY, mouseX, mouseY);
            if (row.sample() != null) {
                row.sample().draw(graphics, sampleX(), y, sampleWidth(), row.height(), mouseX, mouseY);
            }
            y += row.height() + ROW_GAP;
        }
        AxonDrawHelper.disableScissor(graphics);

        int max = maxScroll();
        if (max > 0) {
            int trackX = contentX() + contentWidth() - AxonDrawHelper.SCROLLBAR_WIDTH;
            int thumbH = Math.min(rowsHeight(), Math.max(32, rowsHeight() * rowsHeight() / totalHeight()));
            int thumbY = rowsTop() + (int) ((rowsHeight() - thumbH) * (scroll / max));
            AxonDrawHelper.drawScrollbar(graphics, trackX, rowsTop(), rowsHeight(), thumbY, thumbH);
        }
    }



    private void widgetRow(String label, AbstractWidget widget) {
        rows.add(new Row(label, Math.max(AxonTheme.CONTROL_HEIGHT, widget.getHeight()), widget, null));
    }

    private void sampleRow(String label, int height, Sample sample) {
        rows.add(new Row(label, height, null, sample));
    }

    private void buildButtons() {
        widgetRow("Primary", AxonButton.primary(Component.literal("Save changes"), accentColor, b -> { }));
        widgetRow("Secondary", AxonButton.secondary(Component.literal("Export"), b -> { }));
        widgetRow("Danger", AxonButton.danger(Component.literal("Reset all"), b -> { }));
        AxonButton disabled = AxonButton.primary(Component.literal("Save changes"), accentColor, b -> { });
        disabled.active = false;
        widgetRow("Disabled", disabled);
        widgetRow("Long label, narrow", AxonButton.secondary(
            Component.literal("Export defaults to the modpack config folder"), b -> { }).size(96, AxonTheme.CONTROL_HEIGHT));
        sampleRow("Keyboard keys", AxonTheme.CONTROL_HEIGHT, (g, x, y, w, h, mx, my) -> {
            String[] labels = {"Esc", "R", "Backspace", "Shift", "F12"};
            int[] colors = {AxonTheme.TEXT_PRIMARY, AxonTheme.STATUS_CONFLICT, AxonTheme.STATUS_OK, 0xFFFFFF55, AxonTheme.TEXT_MUTED};
            boolean[] enabled = {true, true, true, true, false};
            int keyX = x;
            for (int i = 0; i < labels.length && keyX + 24 <= x + w; i++) {
                int keyW = i == 2 ? 40 : 24;
                boolean hovered = AxonDrawHelper.isInside(mx, my, keyX, y, keyW, h);
                AxonDrawHelper.drawButtonSprite(g, keyX, y, keyW, h, enabled[i], hovered);
                AxonDrawHelper.drawCenteredTextFit(g, font, labels[i], keyX + keyW / 2, y + h / 2, keyW - 4, colors[i]);
                keyX += keyW + 2;
            }
        });
    }

    private void buildInputs() {
        int fieldWidth = Math.min(200, sampleWidth());
        widgetRow("Search, empty", new AxonSearchBox(font, 0, 0, fieldWidth, Component.literal("Search keybinds, mods...")));
        AxonSearchBox filled = new AxonSearchBox(font, 0, 0, fieldWidth, Component.literal("Search"));
        filled.setValue("diamond");
        widgetRow("Search, with text", filled);
        AxonSearchBox plain = new AxonSearchBox(font, 0, 0, Math.min(120, fieldWidth), Component.literal("Group name"))
            .setIconVisible(false);
        widgetRow("Plain text field", plain);
        AxonSearchBox locked = new AxonSearchBox(font, 0, 0, Math.min(120, fieldWidth), Component.literal("Read-only"));
        locked.setValue("minecraft:stone");
        locked.setEditable(false);
        widgetRow("Not editable", locked);
        widgetRow("Checkbox, on", new AxonToggle(0, 0, Math.min(160, sampleWidth()), Component.literal("Shapeless"), true, accentColor));
        widgetRow("Checkbox, off", new AxonToggle(0, 0, Math.min(160, sampleWidth()), Component.literal("Player kill only"), false, accentColor));
        AxonToggle disabledToggle = new AxonToggle(0, 0, Math.min(160, sampleWidth()), Component.literal("Disabled"), true, accentColor);
        disabledToggle.active = false;
        widgetRow("Checkbox, disabled", disabledToggle);
        widgetRow("Text area", new AxonTextArea(font, 0, 0, Math.min(240, sampleWidth()), 56, Component.literal("Recipe JSON")));
    }

    private void buildTabs() {
        AxonTabBar counters = new AxonTabBar(0, 0, Math.min(320, sampleWidth()), accentColor)
            .addTab(new AxonTabBar.Tab(Component.literal("All"), 128))
            .addTab(new AxonTabBar.Tab(Component.literal("Conflicts"), 3, AxonTheme.STATUS_CONFLICT))
            .addTab(new AxonTabBar.Tab(Component.literal("Unassigned"), 0, AxonTheme.STATUS_WARN))
            .addTab(new AxonTabBar.Tab(Component.literal("Modified")));
        widgetRow("Filter tabs", counters);
        AxonTabBar narrow = new AxonTabBar(0, 0, Math.min(140, sampleWidth()), accentColor)
            .addTab(new AxonTabBar.Tab(Component.literal("Browser"), 12))
            .addTab(new AxonTabBar.Tab(Component.literal("Editor"), 4));
        widgetRow("Narrow width", narrow);
        sampleRow("Tab sprites", AxonTheme.CONTROL_HEIGHT + 4, (g, x, y, w, h, mx, my) -> {
            String[] labels = {"Normal", "Hover", "Selected"};
            for (int i = 0; i < labels.length; i++) {
                int tabX = x + i * 64;
                if (tabX + 60 > x + w) {
                    break;
                }
                AxonDrawHelper.drawTabSprite(g, tabX, y, 60, h, i == 2, i == 1);
                AxonDrawHelper.drawCenteredText(g, font, labels[i], tabX + 30, y + (h - AxonTheme.FONT_HEIGHT) / 2 + 1,
                    AxonTheme.TEXT_PRIMARY);
            }
        });
    }

    private void buildLists() {
        int listWidth = Math.min(240, sampleWidth());
        AxonScrollList<String> list = new AxonScrollList<>(0, 0, listWidth, 88, 20, accentColor,
            (g, item, x, y, w, h, hovered, selected) -> {
                AxonDrawHelper.drawText(g, font, item, x + 4, y + (h - AxonTheme.FONT_HEIGHT) / 2, AxonTheme.TEXT_PRIMARY);
                String status = item.endsWith("3") ? "Conflict" : "Available";
                int color = item.endsWith("3") ? AxonTheme.STATUS_CONFLICT : AxonTheme.STATUS_OK;
                AxonDrawHelper.drawText(g, font, status, x + w - 4 - font.width(status), y + (h - AxonTheme.FONT_HEIGHT) / 2, color);
            });
        list.setItems(IntStream.rangeClosed(1, 14).mapToObj(i -> "Row " + i).toList());
        widgetRow("Scroll list", list);
        AxonScrollList<String> single = new AxonScrollList<>(0, 0, listWidth, 20, 20, accentColor,
            (g, item, x, y, w, h, hovered, selected) -> AxonDrawHelper.drawText(g, font,
                AxonDrawHelper.ellipsize(font, item, w - 8), x + 4, y + (h - AxonTheme.FONT_HEIGHT) / 2, AxonTheme.TEXT_PRIMARY));
        single.setItems(List.of("minecraft:chests/simple_dungeon_with_a_very_long_identifier_path"));
        widgetRow("Long row text", single);
        sampleRow("Table header", AxonTheme.CONTROL_HEIGHT, (g, x, y, w, h, mx, my) -> {
            int textY = y + (h - AxonTheme.FONT_HEIGHT) / 2;
            AxonDrawHelper.drawText(g, font, "Action", x + 4, textY, AxonTheme.TEXT_SECONDARY);
            if (w > 160) {
                AxonDrawHelper.drawText(g, font, "Key", x + w / 2, textY, AxonTheme.TEXT_SECONDARY);
            }
            AxonDrawHelper.drawHLine(g, x, y + h - 1, w, AxonTheme.BORDER_SUBTLE);
        });
    }

    private void buildSlots() {
        sampleRow("Slots", 18, (g, x, y, w, h, mx, my) -> {
            ItemStack[] stacks = {ItemStack.EMPTY, new ItemStack(Items.DIAMOND, 12), new ItemStack(Items.IRON_PICKAXE),
                new ItemStack(Items.OAK_LOG, 64)};
            for (int i = 0; i < stacks.length; i++) {
                int slotX = x + i * 20;
                boolean hovered = AxonDrawHelper.isInside(mx, my, slotX, y, 18, 18);
                AxonDrawHelper.drawSlot(g, slotX, y, 18, hovered);
                AxonDrawHelper.drawItemWithCount(g, font, stacks[i], slotX + 1, y + 1);
            }
        });
        sampleRow("Container panel", 48, (g, x, y, w, h, mx, my) -> {
            int panelW = Math.min(160, w);
            AxonDrawHelper.drawContainerPanel(g, x, y, panelW, h);
            AxonDrawHelper.drawFlatText(g, font, AxonDrawHelper.ellipsize(font, "Crafting", panelW - 14), x + 7, y + 6, 0xFF404040);
            AxonDrawHelper.drawSlot(g, x + 7, y + 20, 18, false);
            AxonDrawHelper.drawItem(g, new ItemStack(Items.STICK), x + 8, y + 21);
            AxonDrawHelper.drawSlot(g, x + 31, y + 20, 18, false);
        });
        sampleRow("Item, no slot", 16, (g, x, y, w, h, mx, my) ->
            AxonDrawHelper.drawItemWithCount(g, font, new ItemStack(Items.EMERALD, 3), x, y));
    }

    private void buildText() {
        sampleRow("Text colors", AxonTheme.FONT_HEIGHT + 4, (g, x, y, w, h, mx, my) -> {
            int tx = AxonDrawHelper.drawText(g, font, "Primary", x, y + 2, AxonTheme.TEXT_PRIMARY) + 8;
            tx = AxonDrawHelper.drawText(g, font, "Secondary", tx, y + 2, AxonTheme.TEXT_SECONDARY) + 8;
            AxonDrawHelper.drawText(g, font, "Muted", tx, y + 2, AxonTheme.TEXT_MUTED);
        });
        sampleRow("Status text", AxonTheme.BADGE_HEIGHT, (g, x, y, w, h, mx, my) -> {
            int bx = x;
            bx += AxonDrawHelper.drawStatusBadge(g, font, "Saved", bx, y, AxonTheme.STATUS_OK, false) + 4;
            bx += AxonDrawHelper.drawStatusBadge(g, font, "Unsaved", bx, y, AxonTheme.STATUS_WARN, false) + 4;
            AxonDrawHelper.drawStatusBadge(g, font, "Conflict", bx, y, AxonTheme.STATUS_CONFLICT, true);
        });
        sampleRow("Truncated text", AxonTheme.FONT_HEIGHT + 4, (g, x, y, w, h, mx, my) ->
            AxonDrawHelper.drawFittedText(g, font, "Hover me: this label is longer than its column and shows a tooltip",
                x, y + 2, Math.min(140, w), AxonTheme.TEXT_PRIMARY, mx, my));
        sampleRow("Accent colors", 8, (g, x, y, w, h, mx, my) -> {
            int[] accents = {AxonTheme.ACCENT_CORE, AxonTheme.ACCENT_KEYBINDS, AxonTheme.ACCENT_RECIPES,
                AxonTheme.ACCENT_LOOT, AxonTheme.ACCENT_HUD};
            for (int i = 0; i < accents.length; i++) {
                AxonDrawHelper.drawDot(g, x + i * 12, y, 8, accents[i]);
            }
        });
        sampleRow("Panel", 32, (g, x, y, w, h, mx, my) -> {
            AxonDrawHelper.drawPanel(g, x, y, Math.min(120, w), h);
            AxonDrawHelper.drawText(g, font, "BG_ELEVATED", x + 4, y + 4, AxonTheme.TEXT_SECONDARY);
        });
        sampleRow("Separators", 8, (g, x, y, w, h, mx, my) -> {
            AxonDrawHelper.drawHeaderSeparator(g, x, y, Math.min(160, w));
            AxonDrawHelper.drawFooterSeparator(g, x, y + 5, Math.min(160, w));
        });
        sampleRow("Checkbox sprites", AxonDrawHelper.CHECKBOX_SIZE, (g, x, y, w, h, mx, my) -> {
            for (int i = 0; i < 4; i++) {
                AxonDrawHelper.drawCheckbox(g, x + i * 20, y, i >= 2, i % 2 == 1);
            }
        });
        sampleRow("Scrollbar sprite", 40, (g, x, y, w, h, mx, my) ->
            AxonDrawHelper.drawScrollbar(g, x, y, h, y + 8, 16));
    }

    private void buildStates() {
        sampleRow("Loading", 24, (g, x, y, w, h, mx, my) ->
            AxonDrawHelper.drawFittedText(g, font, "Loading loot tables from the server...", x, y + 8, w,
                AxonTheme.TEXT_SECONDARY, mx, my));
        sampleRow("Empty", 24, (g, x, y, w, h, mx, my) ->
            AxonDrawHelper.drawFittedText(g, font, "No recipes match \"diamond sword\"", x, y + 8, w,
                AxonTheme.TEXT_MUTED, mx, my));
        sampleRow("Error", 24, (g, x, y, w, h, mx, my) ->
            AxonDrawHelper.drawFittedText(g, font, "Could not save: the server refused the change (no permission)",
                x, y + 8, w, AxonTheme.STATUS_CONFLICT, mx, my));
        sampleRow("Focus", AxonTheme.CONTROL_HEIGHT, (g, x, y, w, h, mx, my) ->
            AxonDrawHelper.drawFittedText(g, font, "Press Tab to move focus between the widgets on other pages", x,
                y + 6, w, AxonTheme.TEXT_SECONDARY, mx, my));
    }

    private void buildMissing() {
        String[] missing = {
            "Dropdown: not in core yet",
            "Dialog (AxonModal): planned, vanilla ConfirmScreen is used meanwhile",
            "Context menu: not in core yet",
            "Notification / toast: not in core yet",
            "Loading, empty and error states: text patterns only, no shared widget",
            "Probability bar: module-local in axonos_loot (LootGui)"
        };
        for (String line : missing) {
            sampleRow("", AxonTheme.FONT_HEIGHT + 4, (g, x, y, w, h, mx, my) ->
                AxonDrawHelper.drawFittedText(g, font, line, x, y + 2, w, AxonTheme.TEXT_SECONDARY, mx, my));
        }
    }
}
