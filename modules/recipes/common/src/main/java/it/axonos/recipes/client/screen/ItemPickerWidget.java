package it.axonos.recipes.client.screen;

import net.minecraft.client.input.MouseButtonEvent;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

 
public class ItemPickerWidget extends AbstractWidget {

     
    public record Entry(String value, ItemStack icon, String label, String detail) {
    }

    public static final int CELL = 20;

    private final Consumer<String> onPick;
    private final int accentColor;
    private List<Entry> entries = new ArrayList<>();
    private boolean listMode;
    private double scroll;

    public ItemPickerWidget(int x, int y, int width, int height, int accentColor, Consumer<String> onPick) {
        super(x, y, width, height, Component.literal("Item picker"));
        this.accentColor = accentColor;
        this.onPick = onPick;
    }

    public void setEntries(List<Entry> entries, boolean listMode) {
        this.entries = entries;
        this.listMode = listMode;
        setScroll(scroll);
    }

    public double getScroll() {
        return scroll;
    }

    public void setScroll(double value) {
        scroll = Math.clamp(value, 0, maxScroll());
    }

    private int columns() {
        return listMode ? 1 : Math.max(1, (width - 4) / CELL);
    }

    private int rows() {
        int columns = columns();
        return (entries.size() + columns - 1) / columns;
    }

    private int maxScroll() {
        return Math.max(0, rows() * CELL - height);
    }

    @Nullable
    public Entry entryAt(double mouseX, double mouseY) {
        if (mouseX < getX() || mouseY < getY() || mouseX >= getX() + width - 4 || mouseY >= getY() + height) {
            return null;
        }
        int row = (int) ((mouseY - getY() + scroll) / CELL);
        int col = listMode ? 0 : (int) ((mouseX - getX()) / CELL);
        if (col >= columns()) {
            return null;
        }
        int index = row * columns() + col;
        return index >= 0 && index < entries.size() ? entries.get(index) : null;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        Entry entry = entryAt(mouseX, mouseY);
        if (entry != null) {
            onPick.accept(entry.value());
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isMouseOver(mouseX, mouseY)) {
            return false;
        }
        setScroll(scroll - scrollY * CELL * 2);
        return true;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        Font font = Minecraft.getInstance().font;
        Entry hovered = isHovered() ? entryAt(mouseX, mouseY) : null;
        int columns = columns();
        int firstRow = (int) (scroll / CELL);
        int lastRow = Math.min(rows() - 1, (int) ((scroll + height) / CELL));

        AxonDrawHelper.enableScissor(graphics, getX(), getY(), width, height);
        for (int row = firstRow; row <= lastRow; row++) {
            for (int col = 0; col < columns; col++) {
                int index = row * columns + col;
                if (index >= entries.size()) {
                    break;
                }
                Entry entry = entries.get(index);
                int x = getX() + col * CELL;
                int y = getY() + row * CELL - (int) scroll;
                boolean hot = entry == hovered;
                if (listMode) {
                    int w = width - 4;
                    AxonDrawHelper.drawPanel(graphics, x, y, w, CELL - 2, hot ? AxonTheme.BG_HOVER : AxonTheme.BG_ELEVATED,
                        hot ? accentColor : AxonTheme.BORDER_SUBTLE);
                    AxonDrawHelper.drawItem(graphics, entry.icon(), x + 1, y + 1);
                    int detailW = font.width(entry.detail());
                    AxonDrawHelper.drawText(graphics, font, AxonDrawHelper.ellipsize(font, entry.label(), w - 32 - detailW),
                        x + 22, y + 5, AxonTheme.TEXT_PRIMARY);
                    AxonDrawHelper.drawText(graphics, font, entry.detail(), x + w - 6 - detailW, y + 5, AxonTheme.TEXT_MUTED);
                } else {
                    AxonDrawHelper.drawPanel(graphics, x, y, CELL - 2, CELL - 2, hot ? AxonTheme.BG_HOVER : AxonTheme.BG_ELEVATED,
                        hot ? accentColor : AxonTheme.BORDER_SUBTLE);
                    AxonDrawHelper.drawItem(graphics, entry.icon(), x + 1, y + 1);
                }
            }
        }
        AxonDrawHelper.disableScissor(graphics);

        int max = maxScroll();
        if (max > 0) {
            int trackX = getX() + width - 2;
            AxonDrawHelper.fill(graphics, trackX, getY(), 2, height, AxonTheme.BORDER_SUBTLE);
            int thumbH = Math.max(16, height * height / (rows() * CELL));
            int thumbY = getY() + (int) ((height - thumbH) * (scroll / max));
            AxonDrawHelper.fill(graphics, trackX, thumbY, 2, thumbH, AxonTheme.BORDER_FOCUS);
        }
        if (entries.isEmpty()) {
            AxonDrawHelper.drawText(graphics, font, "No matches", getX() + 4, getY() + 4, AxonTheme.TEXT_MUTED);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, Component.literal(entries.size() + " results"));
    }
}
