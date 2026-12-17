package it.axonos.core.client.gui;

import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

 
public class AxonToggle extends AbstractButton {

     
    @FunctionalInterface
    public interface OnChange {
        void onChange(AxonToggle toggle, boolean value);
    }

    private final int accentColor;
    private boolean value;
    @Nullable
    private OnChange onChange;

    public AxonToggle(int x, int y, int width, Component label, boolean value, int accentColor) {
        this(x, y, width, AxonTheme.CONTROL_HEIGHT, label, value, accentColor);
    }

    public AxonToggle(int x, int y, int width, int height, Component label, boolean value, int accentColor) {
        super(x, y, width, height, label);
        this.value = value;
        this.accentColor = accentColor;
    }

     
    public AxonToggle onChange(@Nullable OnChange listener) {
        this.onChange = listener;
        return this;
    }

    public boolean getValue() {
        return value;
    }

     
    public void setValue(boolean value) {
        this.value = value;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        value = !value;
        if (onChange != null) {
            onChange.onChange(this, value);
        }
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        Font font = Minecraft.getInstance().font;
        boolean hot = active && (isHovered() || isFocused());
        if (hot) {
            AxonDrawHelper.fill(graphics, getX(), getY(), width, height, AxonTheme.BG_HOVER);
        }

         
        int box = AxonDrawHelper.CHECKBOX_SIZE;
        int boxY = getY() + (height - box) / 2;
        int boxX = getX() + 2;
        AxonDrawHelper.drawCheckbox(graphics, boxX, boxY, value, hot);

        int textX = boxX + box + AxonTheme.GRID;
        int textColor = active ? AxonTheme.TEXT_PRIMARY : AxonTheme.TEXT_SECONDARY;
        String full = getMessage().getString();
        String label = AxonDrawHelper.ellipsize(font, full, getX() + width - AxonTheme.GRID - textX);
        AxonDrawHelper.drawText(graphics, font, label, textX, getY() + (height - AxonTheme.FONT_HEIGHT) / 2, textColor);
        if (isHovered() && !label.equals(full)) {
            AxonDrawHelper.showTooltip(graphics, java.util.List.of(getMessage()));
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, Component.empty().append(getMessage()).append(value ? ": On" : ": Off"));
    }
}
