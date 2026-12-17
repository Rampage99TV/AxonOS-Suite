package it.axonos.core.client.gui;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.sdl.SDLScancode;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

 
public class AxonScrollList<T> extends AbstractWidget {

     
    @FunctionalInterface
    public interface RowRenderer<T> {
        void extractRenderState(GuiGraphicsExtractor graphics, T item, int x, int y, int width, int height, boolean hovered, boolean selected);
    }

     
    public static final int ROW_GAP = 2;
    private static final int SCROLLBAR = AxonDrawHelper.SCROLLBAR_WIDTH;

    private final List<T> items = new ArrayList<>();
    private final int rowHeight;
    private final int accentColor;
    private final RowRenderer<T> renderer;
    @Nullable
    private T selected;
    @Nullable
    private Consumer<T> onSelect;
    private double scroll;

    public AxonScrollList(int x, int y, int width, int height, int rowHeight, int accentColor, RowRenderer<T> renderer) {
        super(x, y, width, height, Component.empty());
        this.rowHeight = rowHeight;
        this.accentColor = accentColor;
        this.renderer = renderer;
    }

     
    public AxonScrollList<T> onSelect(@Nullable Consumer<T> listener) {
        this.onSelect = listener;
        return this;
    }

     
    public void setItems(Collection<? extends T> newItems) {
        items.clear();
        items.addAll(newItems);
        scroll = Math.clamp(scroll, 0, maxScroll());
    }

    public List<T> getItems() {
        return items;
    }

    @Nullable
    public T getSelected() {
        return selected;
    }

     
    public void setSelected(@Nullable T item) {
        this.selected = item;
    }

    public double getScroll() {
        return scroll;
    }

    public void setScroll(double scroll) {
        this.scroll = Math.clamp(scroll, 0, maxScroll());
    }

     
    public void scrollToSelected() {
        int index = selected == null ? -1 : items.indexOf(selected);
        if (index < 0) {
            return;
        }
        int top = index * (rowHeight + ROW_GAP);
        if (top < scroll) {
            setScroll(top);
        } else if (top + rowHeight > scroll + height) {
            setScroll(top + rowHeight - height);
        }
    }

    private int contentHeight() {
        return items.isEmpty() ? 0 : items.size() * (rowHeight + ROW_GAP) - ROW_GAP;
    }

    private int maxScroll() {
        return Math.max(0, contentHeight() - height);
    }

    private int rowWidth() {
        return width - (maxScroll() > 0 ? SCROLLBAR + ROW_GAP : 0);
    }

    private int indexAt(double mouseX, double mouseY) {
        if (mouseX < getX() || mouseX >= getX() + rowWidth() || mouseY < getY() || mouseY >= getY() + height) {
            return -1;
        }
        int offset = (int) (mouseY - getY() + scroll);
        int index = offset / (rowHeight + ROW_GAP);
        if (offset % (rowHeight + ROW_GAP) >= rowHeight || index >= items.size()) {
            return -1;
        }
        return index;
    }

    private void select(T item) {
        if (!Objects.equals(item, selected)) {
            selected = item;
            if (onSelect != null) {
                onSelect.accept(item);
            }
        }
    }

     

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int index = indexAt(mouseX, mouseY);
        if (index >= 0) {
            select(items.get(index));
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!visible || !isMouseOver(mouseX, mouseY) || maxScroll() == 0) {
            return false;
        }
        setScroll(scroll - scrollY * (rowHeight + ROW_GAP));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        int modifiers = event.modifiers();
        if (!active || !visible || items.isEmpty()) {
            return false;
        }
        int index = selected == null ? -1 : items.indexOf(selected);
        if (keyCode == SDLScancode.SDL_SCANCODE_DOWN) {
            select(items.get(Math.min(items.size() - 1, index + 1)));
        } else if (keyCode == SDLScancode.SDL_SCANCODE_UP) {
            select(items.get(Math.max(0, index - 1)));
        } else {
            return false;
        }
        scrollToSelected();
        return true;
    }

     

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        int hoveredIndex = isHovered() ? indexAt(mouseX, mouseY) : -1;
        int rowW = rowWidth();
        int stride = rowHeight + ROW_GAP;
        int first = Math.max(0, (int) (scroll / stride));
        int last = Math.min(items.size() - 1, (int) ((scroll + height) / stride));

        AxonDrawHelper.enableScissor(graphics, getX(), getY(), width, height);
        for (int i = first; i <= last; i++) {
            T item = items.get(i);
            int rowY = getY() + i * stride - (int) scroll;
            boolean hovered = i == hoveredIndex;
            boolean isSelected = Objects.equals(item, selected);
             
             
            if (isSelected) {
                AxonDrawHelper.drawPanel(graphics, getX(), rowY, rowW, rowHeight, 0xFF000000,
                    isFocused() ? AxonTheme.TEXT_PRIMARY : AxonTheme.BORDER_FOCUS);
            } else if (hovered) {
                AxonDrawHelper.fill(graphics, getX(), rowY, rowW, rowHeight, AxonTheme.BG_HOVER);
            }
            renderer.extractRenderState(graphics, item, getX(), rowY, rowW, rowHeight, hovered, isSelected);
        }
        AxonDrawHelper.disableScissor(graphics);

        int max = maxScroll();
        if (max > 0) {
            int trackX = getX() + width - SCROLLBAR;
            int thumbH = Math.max(AxonTheme.GRID * 8, height * height / contentHeight());
            thumbH = Math.min(height, thumbH);
            int thumbY = getY() + (int) ((height - thumbH) * (scroll / max));
            AxonDrawHelper.drawScrollbar(graphics, trackX, getY(), height, thumbY, thumbH);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, Component.literal(items.size() + " entries"));
    }
}
