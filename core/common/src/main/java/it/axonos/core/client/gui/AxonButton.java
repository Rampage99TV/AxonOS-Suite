package it.axonos.core.client.gui;

import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

 
public class AxonButton extends AbstractButton {

     
    public enum Variant {
        PRIMARY,
        SECONDARY,
        DANGER
    }

     
    @FunctionalInterface
    public interface OnPress {
        void onPress(AxonButton button);
    }

     
    public static final int PADDING_X = 8;

    private final OnPress onPress;
    private Variant variant;
    private int accentColor;

    public AxonButton(int x, int y, int width, int height, Component message, Variant variant, int accentColor, OnPress onPress) {
        super(x, y, width, height, message);
        this.variant = variant;
        this.accentColor = accentColor;
        this.onPress = onPress;
    }

     

     
    public static AxonButton primary(Component message, int accentColor, OnPress onPress) {
        return new AxonButton(0, 0, preferredWidth(message), AxonTheme.CONTROL_HEIGHT, message, Variant.PRIMARY, accentColor, onPress);
    }

     
    public static AxonButton secondary(Component message, OnPress onPress) {
        return new AxonButton(0, 0, preferredWidth(message), AxonTheme.CONTROL_HEIGHT, message, Variant.SECONDARY, AxonTheme.BORDER_FOCUS, onPress);
    }

     
    public static AxonButton danger(Component message, OnPress onPress) {
        return new AxonButton(0, 0, preferredWidth(message), AxonTheme.CONTROL_HEIGHT, message, Variant.DANGER, AxonTheme.STATUS_CONFLICT, onPress);
    }

     
    public static int preferredWidth(Component message) {
        int raw = Minecraft.getInstance().font.width(message) + 2 * PADDING_X;
        return (raw + AxonTheme.GRID - 1) / AxonTheme.GRID * AxonTheme.GRID;
    }

     

     
    public AxonButton at(int x, int y) {
        setPosition(x, y);
        return this;
    }

     
    public AxonButton size(int width, int height) {
        setSize(width, height);
        return this;
    }

    public Variant getVariant() {
        return variant;
    }

    public void setVariant(Variant variant) {
        this.variant = variant;
    }

    public int getAccentColor() {
        return accentColor;
    }

    public void setAccentColor(int accentColor) {
        this.accentColor = accentColor;
    }

     

    @Override
    public void onPress(InputWithModifiers input) {
        onPress.onPress(this);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        boolean hot = active && (isHovered() || isFocused());
         
         
        AxonDrawHelper.drawButtonSprite(graphics, getX(), getY(), width, height, active, hot);

        int text;
        if (!active) {
            text = AxonTheme.TEXT_SECONDARY;
        } else if (variant == Variant.DANGER) {
            text = AxonTheme.STATUS_CONFLICT;
        } else {
            text = hot && variant == Variant.PRIMARY ? 0xFFFFFFA0 : AxonTheme.TEXT_PRIMARY;
        }

        Font font = Minecraft.getInstance().font;
        String full = getMessage().getString();
        String label = AxonDrawHelper.ellipsize(font, full, width - 2 * AxonTheme.GRID);
        int textY = getY() + (height - AxonTheme.FONT_HEIGHT) / 2;
        AxonDrawHelper.drawCenteredText(graphics, font, label, getX() + width / 2, textY, text);
        if (isHovered() && !label.equals(full)) {
            AxonDrawHelper.showTooltip(graphics, java.util.List.of(getMessage()));
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
