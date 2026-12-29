package it.axonos.core.client.gui;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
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
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.IntConsumer;

 
public class AxonTabBar extends AbstractWidget {

     
    public static final int GAP = 4;
     
    public static final int PADDING_X = 6;

     
    public static final class Tab {
        private final Component label;
        private final int swatchColor;
        private int count;

         
        public Tab(Component label, int count, int swatchColor) {
            this.label = label;
            this.count = count;
            this.swatchColor = swatchColor;
        }

        public Tab(Component label, int count) {
            this(label, count, 0);
        }

        public Tab(Component label) {
            this(label, -1, 0);
        }

        public Component getLabel() {
            return label;
        }

        public int getCount() {
            return count;
        }

        public int getSwatchColor() {
            return swatchColor;
        }
    }

    private final List<Tab> tabs = new ArrayList<>();
    private final int accentColor;
    private int selected;
    @Nullable
    private IntConsumer onSelect;

    public AxonTabBar(int x, int y, int width, int accentColor) {
        this(x, y, width, AxonTheme.CONTROL_HEIGHT, accentColor);
    }

    public AxonTabBar(int x, int y, int width, int height, int accentColor) {
        super(x, y, width, height, Component.empty());
        this.accentColor = accentColor;
    }

     

     
    public AxonTabBar addTab(Tab tab) {
        tabs.add(tab);
        return this;
    }

    public List<Tab> getTabs() {
        return Collections.unmodifiableList(tabs);
    }

     
    public void setCount(int index, int count) {
        tabs.get(index).count = count;
    }

    public int getSelected() {
        return selected;
    }

     
    public void setSelected(int index) {
        if (index < 0 || index >= tabs.size() || index == selected) {
            return;
        }
        selected = index;
        if (onSelect != null) {
            onSelect.accept(index);
        }
    }

     
    public AxonTabBar onSelect(@Nullable IntConsumer listener) {
        this.onSelect = listener;
        return this;
    }

     

    private static String countText(Tab tab) {
        return "(" + tab.count + ")";
    }

    private int tabWidth(Font font, Tab tab, boolean withCount) {
        int w = 2 * PADDING_X + font.width(tab.label);
        if (withCount && tab.count >= 0) {
            w += GAP + font.width(countText(tab));
        }
        return w;
    }

     
    private int[] layout(Font font) {
        int[] widths = new int[tabs.size()];
        for (int pass = 0; pass < 2; pass++) {
            int total = GAP * Math.max(0, tabs.size() - 1);
            for (int i = 0; i < tabs.size(); i++) {
                widths[i] = tabWidth(font, tabs.get(i), pass == 0);
                total += widths[i];
            }
            if (total <= width) {
                return widths;
            }
        }
        int each = tabs.isEmpty() ? 0 : (width - GAP * (tabs.size() - 1)) / tabs.size();
        Arrays.fill(widths, Math.max(0, each));
        return widths;
    }

    private boolean countsVisible(Font font, int[] widths) {
        for (int i = 0; i < tabs.size(); i++) {
            if (tabs.get(i).count >= 0) {
                return widths[i] >= tabWidth(font, tabs.get(i), true);
            }
        }
        return false;
    }

    private int tabAt(double mouseX, double mouseY) {
        if (mouseY < getY() || mouseY >= getY() + height) {
            return -1;
        }
        int[] widths = layout(Minecraft.getInstance().font);
        int x = getX();
        for (int i = 0; i < widths.length; i++) {
            if (mouseX >= x && mouseX < x + widths[i]) {
                return i;
            }
            x += widths[i] + GAP;
        }
        return -1;
    }

     

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int index = tabAt(mouseX, mouseY);
        if (index >= 0) {
            setSelected(index);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        int modifiers = event.modifiers();
        if (!active || !visible || tabs.isEmpty()) {
            return false;
        }
        if (keyCode == SDLScancode.SDL_SCANCODE_LEFT) {
            setSelected((selected - 1 + tabs.size()) % tabs.size());
            return true;
        }
        if (keyCode == SDLScancode.SDL_SCANCODE_RIGHT) {
            setSelected((selected + 1) % tabs.size());
            return true;
        }
        return false;
    }

     

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        Font font = Minecraft.getInstance().font;
        int[] widths = layout(font);
        boolean showCounts = countsVisible(font, widths);
        int hoveredTab = isHovered() ? tabAt(mouseX, mouseY) : -1;
        int textY = getY() + (height - AxonTheme.FONT_HEIGHT) / 2;

        int x = getX();
        for (int i = 0; i < tabs.size(); i++) {
            Tab tab = tabs.get(i);
            int w = widths[i];
            boolean isSelected = i == selected;
            boolean isHot = i == hoveredTab || (isFocused() && isSelected);

             
            if (isSelected) {
                AxonDrawHelper.drawTextFieldSprite(graphics, x, getY(), w, height, true);
            } else {
                AxonDrawHelper.drawButtonSprite(graphics, x, getY(), w, height, active, isHot);
            }

            int cx = x + PADDING_X;
            int innerRight = x + w - PADDING_X;
            String count = showCounts && tab.count >= 0 ? countText(tab) : null;
            int countWidth = count != null ? GAP + font.width(count) : 0;
            String label = AxonDrawHelper.ellipsize(font, tab.label.getString(), Math.max(0, innerRight - cx - countWidth));
            boolean countHidden = tab.count >= 0 && count == null;
            if (i == hoveredTab && (countHidden || !label.equals(tab.label.getString()))) {
                 
                AxonDrawHelper.showTooltip(graphics, java.util.List.of(tab.count >= 0
                    ? Component.empty().append(tab.label).append(" " + countText(tab)) : tab.label));
            }
            int labelColor = isSelected ? AxonTheme.TEXT_PRIMARY : active ? 0xFFE0E0E0 : AxonTheme.TEXT_SECONDARY;
            cx = AxonDrawHelper.drawText(graphics, font, label, cx, textY, labelColor);
            if (count != null) {
                int countColor = tab.swatchColor != 0 && tab.count > 0 ? tab.swatchColor : AxonTheme.TEXT_SECONDARY;
                AxonDrawHelper.drawText(graphics, font, count, cx + GAP, textY, countColor);
            }
            x += w + GAP;
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        if (selected < tabs.size()) {
            Tab tab = tabs.get(selected);
            Component text = tab.count >= 0
                ? Component.empty().append(tab.label).append(" " + countText(tab))
                : tab.label;
            output.add(NarratedElementType.TITLE, text);
        }
    }
}
