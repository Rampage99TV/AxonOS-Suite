package it.axonos.core.internal.client;

import it.axonos.core.client.gui.AxonButton;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonScreen;
import it.axonos.core.client.gui.AxonScrollList;
import it.axonos.core.client.gui.AxonSearchBox;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.core.history.AxonHistory;
import it.axonos.core.history.HistoryBook;
import it.axonos.core.history.HistoryRow;
import it.axonos.core.history.HistoryText;
import it.axonos.core.history.LocalHistoryModule;
import it.axonos.core.history.network.HistoryRequestPayload;
import it.axonos.core.history.network.HistorySyncPayload;
import it.axonos.core.network.AxonNetwork;
import it.axonos.core.util.AxonRegistryHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;


public final class HistoryScreen extends AxonScreen {

    private static final int PAD = AxonTheme.GRID * 2;
    private static final int GAP = AxonTheme.GRID;
    private static final int ROW = 24;
    private static final int ICON = 16;
    private static final int MAX_WIDTH = 440;
    private static final int LINE = 10;

    private record Key(boolean local, long id) {
    }

    private record Line(Key key, HistoryRow row) {
    }

    private static final class ClockButton extends AxonButton {

        private ClockButton(int x, int y, OnPress onPress) {
            super(x, y, AxonTheme.CONTROL_HEIGHT, AxonTheme.CONTROL_HEIGHT, CommonComponents.EMPTY, Variant.SECONDARY, AxonTheme.BORDER_FOCUS, onPress);
            setTooltip(Tooltip.create(HistoryText.of("title")));
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            super.extractContents(graphics, mouseX, mouseY, partialTick);
            AxonDrawHelper.drawItemTexture(graphics, "clock_00", getX() + (getWidth() - ICON) / 2, getY() + (getHeight() - ICON) / 2);
        }
    }

    private final String module;
    private final DateFormat dates = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT);
    private final Map<String, ItemStack> icons = new HashMap<>();
    private List<HistoryRow> packRows = List.of();
    private List<Line> lines = List.of();
    private boolean onlyModule;
    private String query = "";
    private double scroll;
    private boolean requested;
    private boolean waiting;
    private boolean changed;
    private Component message = CommonComponents.EMPTY;
    private List<FormattedCharSequence> messageLines = List.of();
    private int messageY;
    @Nullable
    private Key selected;
    @Nullable
    private AxonScrollList<Line> list;
    @Nullable
    private AxonButton revertButton;

    public HistoryScreen(@Nullable Screen parent, String module) {
        super(HistoryText.of("title"), AxonTheme.ACCENT_CORE, parent);
        this.module = module;
        this.onlyModule = !module.isEmpty();
    }

    public static AxonButton button(AxonScreen parent, String module, int x, int y) {
        return new ClockButton(x, y, pressed -> Minecraft.getInstance().gui.setScreen(new HistoryScreen(parent, module)));
    }

    public void onSync(HistorySyncPayload payload) {
        packRows = payload.rows();
        finished(payload.changed(), payload.message());
    }

    private void finished(boolean didChange, Component text) {
        waiting = false;
        changed |= didChange;
        message = text;
        rebuildWidgets();
    }

    private void load() {
        List<Line> all = new ArrayList<>();
        AxonHistory.local().entries().forEach(entry -> all.add(new Line(new Key(true, entry.id()), HistoryRow.of(entry))));
        packRows.forEach(row -> all.add(new Line(new Key(false, row.id()), row)));
        all.sort(Comparator.comparingLong((Line line) -> line.row().time()).thenComparingLong(line -> line.key().id()).reversed());
        lines = all;
    }

    private List<Line> shown() {
        return lines.stream().filter(line -> !onlyModule || line.row().module().equals(module)).filter(line -> matches(line.row())).toList();
    }

    private boolean matches(HistoryRow row) {
        String text = query.trim().toLowerCase(Locale.ROOT);
        if (text.startsWith("@")) {
            return row.author().toLowerCase(Locale.ROOT).contains(text.substring(1));
        }
        return text.isEmpty() || row.title().getString().toLowerCase(Locale.ROOT).contains(text) || row.module().contains(text)
            || row.note().subject().toLowerCase(Locale.ROOT).contains(text)
            || row.lines().stream().anyMatch(line -> line.toLowerCase(Locale.ROOT).contains(text));
    }

    @Override
    protected void initContent() {
        if (!requested) {
            requested = true;
            if (AxonNetwork.canSendToServer(HistoryRequestPayload.TYPE)) {
                AxonNetwork.sendToServer(new HistoryRequestPayload(HistoryRequestPayload.Action.LIST, 0));
            }
        }
        load();
        int panelWidth = Math.min(MAX_WIDTH, width - 2 * PAD);
        int x = (width - panelWidth) / 2;
        int y = contentY() + PAD;
        int searchWidth = panelWidth;
        if (!module.isEmpty()) {
            Component all = HistoryText.of("show_all");
            Component only = HistoryText.of("show_module", HistoryText.moduleName(module));
            int filterWidth = Math.max(AxonButton.preferredWidth(all), AxonButton.preferredWidth(only));
            addRenderableWidget(AxonButton.secondary(onlyModule ? only : all, button -> {
                onlyModule = !onlyModule;
                scroll = 0;
                selected = null;
                list = null;
                rebuildWidgets();
            }).at(x + panelWidth - filterWidth, y).size(filterWidth, AxonTheme.CONTROL_HEIGHT));
            searchWidth -= filterWidth + GAP;
        }
        AxonSearchBox search = new AxonSearchBox(font, x, y, searchWidth, HistoryText.of("search"));
        search.setValue(query);
        search.onQueryChanged(value -> {
            query = value;
            if (list != null) {
                list.setItems(shown());
                list.setScroll(0);
            }
        });
        addRenderableWidget(search);
        y += AxonTheme.CONTROL_HEIGHT + GAP;

        messageLines = message.getString().isEmpty() ? List.of() : font.split(message, panelWidth);
        messageY = y;
        y += messageLines.size() * LINE + (messageLines.isEmpty() ? 0 : GAP);

        if (list != null) {
            scroll = list.getScroll();
        }
        AxonScrollList<Line> rows = new AxonScrollList<>(x, y, panelWidth, Math.max(ROW, contentY() + contentHeight() - PAD - y), ROW,
            accentColor, this::renderRow);
        list = addRenderableWidget(rows);
        rows.setItems(shown());
        rows.setScroll(scroll);
        rows.onSelect(line -> {
            selected = line.key();
            updateButton();
        });
        rows.setSelected(selectedLine().orElse(null));

        int buttonWidth = 0;
        for (String label : List.of("undo", "redo", "working")) {
            buttonWidth = Math.max(buttonWidth, AxonButton.preferredWidth(HistoryText.of(label)));
        }
        revertButton = addActionRight(AxonButton.primary(HistoryText.of("undo"), accentColor, button -> selectedLine().ifPresent(this::revert))
            .size(buttonWidth, AxonTheme.CONTROL_HEIGHT));
        Component hint = HistoryText.of("hint");
        setStatusHint(font.width(hint) <= width - buttonWidth - 2 * MARGIN - 3 * ACTION_GAP ? hint : null);
        updateButton();
    }

    private Optional<Line> selectedLine() {
        return selected == null ? Optional.empty() : lines.stream().filter(line -> line.key().equals(selected)).findFirst();
    }

    private void updateButton() {
        if (revertButton != null) {
            Line line = selectedLine().orElse(null);
            revertButton.active = !waiting && line != null;
            revertButton.setMessage(HistoryText.of(waiting ? "working" : line != null && line.row().undone() ? "redo" : "undo"));
        }
    }

    private void revert(Line line) {
        if (waiting) {
            return;
        }
        boolean undo = !line.row().undone();
        selected = line.key();
        if (line.key().local()) {
            HistoryBook.Outcome<LocalHistoryModule> outcome = AxonHistory.local().revert(line.key().id(), undo);
            LocalHistoryModule touched = outcome.changed();
            if (touched != null) {
                touched.apply();
            }
            finished(outcome.success(), outcome.message());
            return;
        }
        waiting = true;
        AxonNetwork.sendToServer(new HistoryRequestPayload(undo ? HistoryRequestPayload.Action.UNDO : HistoryRequestPayload.Action.REDO, line.key().id()));
        rebuildWidgets();
    }

    private static Optional<Line> lastUndone(List<Line> shown) {
        long newest = shown.stream().filter(line -> !line.row().undone()).mapToLong(line -> line.row().time()).max().orElse(0);
        return shown.stream().filter(line -> line.row().undone() && line.row().undoneAt() >= newest)
            .max(Comparator.comparingLong(line -> line.row().undoneAt()));
    }

    private void revertLast(boolean undo) {
        List<Line> shown = shown();
        Optional<Line> last = undo ? shown.stream().filter(line -> !line.row().undone()).findFirst() : lastUndone(shown);
        if (last.isPresent()) {
            revert(last.get());
        } else if (!waiting) {
            finished(false, HistoryText.of(undo ? "nothing_to_undo" : "nothing_to_redo"));
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.hasControlDown() && (event.key() == GLFW.GLFW_KEY_Z || event.key() == GLFW.GLFW_KEY_Y)) {
            revertLast(event.key() == GLFW.GLFW_KEY_Z);
            return true;
        }
        return super.keyPressed(event);
    }

    private void renderIcon(GuiGraphicsExtractor graphics, HistoryRow row, int x, int y) {
        ItemStack icon = minecraft == null || minecraft.level == null || row.note().icon().isEmpty() ? ItemStack.EMPTY
            : icons.computeIfAbsent(row.note().icon(), id -> AxonRegistryHelper.item(id).map(ItemStack::new).orElse(ItemStack.EMPTY));
        if (icon.isEmpty()) {
            AxonDrawHelper.drawItemTexture(graphics, row.module().equals("keybinds") ? "trial_key" : "paper", x, y);
        } else {
            AxonDrawHelper.drawItem(graphics, icon, x, y);
        }
    }

    private void renderRow(GuiGraphicsExtractor graphics, Line line, int x, int y, int w, int h, boolean hovered, boolean isSelected) {
        HistoryRow row = line.row();
        renderIcon(graphics, row, x + GAP, y + (h - ICON) / 2);
        int textX = x + GAP + ICON + PAD;
        int right = x + w - GAP;
        if (row.undone()) {
            String label = HistoryText.of("is_undone").getString();
            right -= font.width(label);
            AxonDrawHelper.drawText(graphics, font, label, right, y + (h - AxonTheme.FONT_HEIGHT) / 2, AxonTheme.TEXT_MUTED);
            right -= PAD;
        }
        String detail = HistoryText.moduleName(row.module()) + ", " + (row.author().isEmpty() ? "" : row.author() + ", ") + dates.format(new Date(row.time()));
        AxonDrawHelper.drawText(graphics, font, AxonDrawHelper.ellipsize(font, row.title().getString(), right - textX), textX, y + 3,
            row.undone() ? AxonTheme.TEXT_SECONDARY : AxonTheme.TEXT_PRIMARY);
        AxonDrawHelper.drawText(graphics, font, AxonDrawHelper.ellipsize(font, detail, right - textX), textX, y + 13,
            row.undone() ? AxonTheme.TEXT_MUTED : AxonTheme.TEXT_SECONDARY);
        if (hovered) {
            AxonDrawHelper.showTooltip(graphics, tooltip(row));
        }
    }

    private List<Component> tooltip(HistoryRow row) {
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(row.title());
        for (String line : row.lines()) {
            ChatFormatting color = line.startsWith("+ ") ? ChatFormatting.GREEN : line.startsWith("- ") ? ChatFormatting.RED : ChatFormatting.GRAY;
            tooltip.add(Component.literal(line).withStyle(color));
        }
        if (row.moreLines() > 0) {
            tooltip.add(HistoryText.of("more_lines", row.moreLines()).withStyle(ChatFormatting.DARK_GRAY));
        }
        return tooltip;
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (list == null) {
            return;
        }
        for (int index = 0; index < messageLines.size(); index++) {
            AxonDrawHelper.drawText(graphics, font, messageLines.get(index), list.getX(), messageY + index * LINE, AxonTheme.TEXT_PRIMARY);
        }
        if (list.getItems().isEmpty()) {
            String empty = HistoryText.of(query.isBlank() ? "empty" : "no_results").getString();
            AxonDrawHelper.drawCenteredText(graphics, font, empty, width / 2, list.getY() + PAD, AxonTheme.TEXT_SECONDARY);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        super.onClose();
        if (changed && parent instanceof AxonScreen editor) {
            editor.onHistoryChanged();
        }
    }
}
