package it.axonos.keybinds.client.gui;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.keybinds.model.KeybindEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.sdl.SDLScancode;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

 
public class KeybindTableWidget extends AbstractWidget {

    public static final int HEADER_HEIGHT = 16;
    public static final int ROW_HEIGHT = 20;
     
    public static final int CONDENSED_WIDTH = 420;
    private static final int CELL_PAD = 6;
    private static final int SCROLLBAR = 2;
     
    private static final int RESET_W = 12;

     
    public enum Status {
        LISTENING, CONFLICT, SELECTED, UNSAVED, AVAILABLE, STANDARD
    }

    private final int accentColor;
    private final List<KeybindEntry> rows = new ArrayList<>();
    @Nullable
    private KeybindEntry selected;
    @Nullable
    private Consumer<KeybindEntry> onSelect;
    @Nullable
    private Consumer<KeybindEntry> onKeyCellClick;
    @Nullable
    private Consumer<KeybindEntry> onResetClick;
    @Nullable
    private KeybindEntry listening;
    private double scroll;

    public KeybindTableWidget(int x, int y, int width, int height, int accentColor) {
        super(x, y, width, height, Component.literal("Keybind table"));
        this.accentColor = accentColor;
    }

    public KeybindTableWidget onSelect(@Nullable Consumer<KeybindEntry> listener) {
        this.onSelect = listener;
        return this;
    }

     
    public KeybindTableWidget onKeyCellClick(@Nullable Consumer<KeybindEntry> listener) {
        this.onKeyCellClick = listener;
        return this;
    }

     
    public KeybindTableWidget onResetClick(@Nullable Consumer<KeybindEntry> listener) {
        this.onResetClick = listener;
        return this;
    }

     
    public void setListening(@Nullable KeybindEntry entry) {
        this.listening = entry;
    }

     
    public void setRows(List<KeybindEntry> newRows) {
        rows.clear();
        rows.addAll(newRows);
        setScroll(scroll);
    }

    public List<KeybindEntry> rows() {
        return rows;
    }

    @Nullable
    public KeybindEntry getSelected() {
        return selected;
    }

     
    public void setSelected(@Nullable KeybindEntry entry) {
        this.selected = entry;
    }

    public double getScroll() {
        return scroll;
    }

    public void setScroll(double value) {
        scroll = Math.clamp(value, 0, maxScroll());
    }

    public static Status statusOf(KeybindEntry entry, boolean isSelected, boolean isListening) {
        if (isListening) {
            return Status.LISTENING;
        }
        if (entry.hasConflict()) {
            return Status.CONFLICT;
        }
        if (isSelected) {
            return Status.SELECTED;
        }
        if (entry.isDirty()) {
            return Status.UNSAVED;
        }
        if (entry.isUnbound()) {
            return Status.AVAILABLE;
        }
        return Status.STANDARD;
    }

     

    private int bodyY() {
        return getY() + HEADER_HEIGHT;
    }

    private int bodyHeight() {
        return Math.max(0, height - HEADER_HEIGHT - 1);
    }

    private int maxScroll() {
        return Math.max(0, rows.size() * ROW_HEIGHT - bodyHeight());
    }

    private int innerWidth() {
        return width - 2 - (maxScroll() > 0 ? SCROLLBAR + 2 : 0);
    }

    private boolean condensed() {
        return width < CONDENSED_WIDTH;
    }

     
    private int[] columns() {
        int w = innerWidth();
        if (condensed()) {
            int action = w * 44 / 100;
            int key = w * 22 / 100;
            return new int[]{0, action, action, 0, action, key, action + key, w - action - key};
        }
        int action = w * 32 / 100;
        int mod = w * 26 / 100;
        int key = w * 16 / 100;
        return new int[]{0, action, action, mod, action + mod, key, action + mod + key, w - action - mod - key};
    }

    private int rowAt(double mouseX, double mouseY) {
        if (!AxonDrawHelper.isInside(mouseX, mouseY, getX() + 1, bodyY(), innerWidth(), bodyHeight())) {
            return -1;
        }
        int index = (int) ((mouseY - bodyY() + scroll) / ROW_HEIGHT);
        return index < rows.size() ? index : -1;
    }

     

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int index = rowAt(mouseX, mouseY);
        if (index < 0) {
            return;
        }
        KeybindEntry entry = rows.get(index);
        int[] cols = columns();
        int keyX = getX() + 1 + cols[4];
        if (entry.isModified() && onResetClick != null
            && AxonDrawHelper.isInside(mouseX, mouseY, keyX + cols[5] - RESET_W, 0, RESET_W, Integer.MAX_VALUE)) {
            onResetClick.accept(entry);
            return;
        }
        select(entry);
        if (onKeyCellClick != null && mouseX >= keyX && mouseX < keyX + cols[5]) {
            onKeyCellClick.accept(entry);
        }
    }

    private void select(KeybindEntry entry) {
        if (!Objects.equals(entry, selected)) {
            selected = entry;
            if (onSelect != null) {
                onSelect.accept(entry);
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!visible || !isMouseOver(mouseX, mouseY) || maxScroll() == 0) {
            return false;
        }
        setScroll(scroll - scrollY * ROW_HEIGHT * 2);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        int modifiers = event.modifiers();
        if (!active || !visible || rows.isEmpty() || (keyCode != SDLScancode.SDL_SCANCODE_DOWN && keyCode != SDLScancode.SDL_SCANCODE_UP)) {
            return false;
        }
        int index = selected == null ? -1 : rows.indexOf(selected);
        index = keyCode == SDLScancode.SDL_SCANCODE_DOWN ? Math.min(rows.size() - 1, index + 1) : Math.max(0, index - 1);
        select(rows.get(index));
        int top = index * ROW_HEIGHT;
        if (top < scroll) {
            setScroll(top);
        } else if (top + ROW_HEIGHT > scroll + bodyHeight()) {
            setScroll(top + ROW_HEIGHT - bodyHeight());
        }
        return true;
    }

     

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        Font font = Minecraft.getInstance().font;
        int x = getX();
        int y = getY();
        setScroll(scroll);
        int[] cols = columns();
        int innerX = x + 1;

        AxonDrawHelper.drawPanel(graphics, x, y, width, height, AxonTheme.BG_SURFACE, AxonTheme.BORDER_SUBTLE);

         
        int headerTextY = y + (HEADER_HEIGHT - AxonTheme.FONT_HEIGHT) / 2;
        drawHeaderCell(graphics, font, "Action name", innerX + cols[0], headerTextY, cols[1], mouseX, mouseY);
        if (!condensed()) {
            drawHeaderCell(graphics, font, "Mod / category", innerX + cols[2], headerTextY, cols[3], mouseX, mouseY);
        }
        drawHeaderCell(graphics, font, "Assigned key", innerX + cols[4], headerTextY, cols[5], mouseX, mouseY);
        drawHeaderCell(graphics, font, "Status", innerX + cols[6], headerTextY, cols[7], mouseX, mouseY);
        AxonDrawHelper.drawHLine(graphics, x + 1, bodyY() - 1, width - 2, AxonTheme.BORDER_SUBTLE);

         
        int hoveredIndex = isHovered() ? rowAt(mouseX, mouseY) : -1;
        int first = Math.max(0, (int) (scroll / ROW_HEIGHT));
        int last = Math.min(rows.size() - 1, (int) ((scroll + bodyHeight()) / ROW_HEIGHT));
        AxonDrawHelper.enableScissor(graphics, innerX, bodyY(), innerWidth(), bodyHeight());
        for (int i = first; i <= last; i++) {
            KeybindEntry entry = rows.get(i);
            int rowY = bodyY() + i * ROW_HEIGHT - (int) scroll;
            drawRow(graphics, font, entry, innerX, rowY, cols, entry == selected, i == hoveredIndex, mouseX, mouseY);
        }
        if (rows.isEmpty()) {
            AxonDrawHelper.drawCenteredText(graphics, font, "No keybinds match the current filters", x + width / 2,
                bodyY() + 8, AxonTheme.TEXT_MUTED);
        }
        AxonDrawHelper.disableScissor(graphics);

        int max = maxScroll();
        if (max > 0) {
            int trackX = x + width - SCROLLBAR - 2;
            int trackH = bodyHeight() - 4;
            AxonDrawHelper.fillRounded(graphics, trackX, bodyY() + 2, SCROLLBAR, trackH, AxonTheme.BORDER_SUBTLE);
            int thumbH = Math.max(AxonTheme.GRID * 4, trackH * bodyHeight() / (rows.size() * ROW_HEIGHT));
            int thumbY = bodyY() + 2 + (int) ((trackH - thumbH) * (scroll / max));
            AxonDrawHelper.fillRounded(graphics, trackX, thumbY, SCROLLBAR, thumbH, AxonTheme.BORDER_FOCUS);
        }
    }

    private static void drawHeaderCell(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int w, int mouseX, int mouseY) {
        AxonDrawHelper.drawFittedText(graphics, font, text, x + CELL_PAD, y, w - 2 * CELL_PAD, AxonTheme.TEXT_SECONDARY,
            mouseX, mouseY);
    }

    private void drawRow(GuiGraphicsExtractor graphics, Font font, KeybindEntry entry, int x, int y, int[] cols,
                         boolean isSelected, boolean hovered, int mouseX, int mouseY) {
        int w = innerWidth();
        if (entry == listening || isSelected) {
             
            AxonDrawHelper.drawPanel(graphics, x, y, w, ROW_HEIGHT - 1, 0xFF000000,
                entry == listening ? AxonTheme.TEXT_PRIMARY : AxonTheme.BORDER_FOCUS);
        } else if (hovered) {
            AxonDrawHelper.fill(graphics, x, y, w, ROW_HEIGHT, AxonTheme.BG_HOVER);
        }
        AxonDrawHelper.drawHLine(graphics, x, y + ROW_HEIGHT - 1, w, AxonTheme.withAlpha(AxonTheme.BORDER_SUBTLE, 0x99));

        int textY = y + (ROW_HEIGHT - AxonTheme.FONT_HEIGHT) / 2;
        int actionMax = cols[1] - 2 * CELL_PAD;
        boolean truncated = AxonDrawHelper.drawFittedText(graphics, font, entry.label(), x + cols[0] + CELL_PAD, textY,
            actionMax, AxonTheme.TEXT_PRIMARY, mouseX, mouseY);
        if (condensed() && !truncated && hovered
            && AxonDrawHelper.isInside(mouseX, mouseY, x + cols[0], y, cols[1], ROW_HEIGHT)) {
            AxonDrawHelper.showTooltip(graphics, List.of(Component.literal(entry.label()), Component.literal(entry.modName())));
        }
        if (!condensed()) {
            AxonDrawHelper.drawFittedText(graphics, font, entry.modName(), x + cols[2] + CELL_PAD, textY,
                cols[3] - 2 * CELL_PAD, AxonTheme.TEXT_SECONDARY, mouseX, mouseY);
        }

        boolean isListening = entry == listening;
        int keyX = x + cols[4];
        int keyW = cols[5];
        boolean keyHovered = hovered && mouseX >= keyX && mouseX < keyX + keyW;
        if (keyHovered && !isListening) {
            AxonDrawHelper.drawPanel(graphics, keyX + 2, y + 2, keyW - 4, ROW_HEIGHT - 5, 0, AxonTheme.BORDER_FOCUS);
        }
        boolean showReset = entry.isModified() && !isListening && keyW >= 3 * RESET_W;
        int keyTextW = keyW - 2 * CELL_PAD - (showReset ? RESET_W : 0);
         
        String keyText = isListening ? "> Press a key <"
            : entry.isUnbound() ? "Not bound" : entry.displayKeyName();
        if (isListening && font.width(keyText) > keyTextW) {
            keyText = "> ... <";
        }
        int keyColor = isListening ? 0xFFFFFF55 : entry.isUnbound() ? AxonTheme.TEXT_MUTED
            : entry.isDirty() ? AxonTheme.STATUS_WARN : AxonTheme.TEXT_PRIMARY;
        AxonDrawHelper.drawFittedText(graphics, font, keyText, keyX + CELL_PAD, textY, keyTextW, keyColor, mouseX, mouseY);
        if (showReset) {
            int resetX = keyX + keyW - RESET_W;
            boolean resetHovered = hovered && mouseX >= resetX && mouseX < keyX + keyW;
            AxonDrawHelper.drawCenteredText(graphics, font, "\u21BA", resetX + RESET_W / 2 - 1, textY,
                resetHovered ? accentColor : AxonTheme.TEXT_MUTED);
            if (resetHovered) {
                AxonDrawHelper.showTooltip(graphics, List.of(Component.literal("Reset to default: "
                    + (entry.defaultKey().getValue() == -1 ? "None" : entry.defaultKey().getDisplayName().getString()))));
            }
        } else if (keyHovered && !isListening) {
            AxonDrawHelper.showTooltip(graphics, List.of(Component.literal("Click to rebind (Esc = unbind)")));
        }

        drawStatus(graphics, font, entry, isSelected, isListening, x + cols[6] + CELL_PAD, y + (ROW_HEIGHT - AxonTheme.BADGE_HEIGHT) / 2,
            cols[7] - 2 * CELL_PAD - 2);
    }

    private void drawStatus(GuiGraphicsExtractor graphics, Font font, KeybindEntry entry, boolean isSelected, boolean isListening,
                            int x, int y, int maxW) {
        Status status = statusOf(entry, isSelected, isListening);
        String[] labels;
        int color;
        boolean filled = true;
        switch (status) {
            case LISTENING -> {
                labels = new String[]{"Listening", "..."};
                color = accentColor;
            }
            case CONFLICT -> {
                int n = entry.conflictGroupSize();
                labels = new String[]{"Conflict: " + n + " actions", "Conflict: " + n, "! " + n};
                color = AxonTheme.STATUS_CONFLICT;
            }
            case SELECTED -> {
                labels = new String[]{"Selected", "Sel"};
                color = accentColor;
            }
            case UNSAVED -> {
                labels = new String[]{"Unsaved", "*"};
                color = AxonTheme.STATUS_WARN;
                filled = false;
            }
            case AVAILABLE -> {
                labels = new String[]{"Available", "Free", "-"};
                color = AxonTheme.STATUS_OK;
                filled = false;
            }
            default -> {
                labels = new String[]{"Standard", "Std", "-"};
                color = AxonTheme.TEXT_SECONDARY;
                filled = false;
            }
        }
        for (String label : labels) {
            if (AxonDrawHelper.badgeWidth(font, label) <= maxW) {
                AxonDrawHelper.drawBadge(graphics, font, label, x, y, color, filled);
                return;
            }
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, Component.literal(rows.size() + " keybinds"));
    }
}
