package it.axonos.core.client.gui;

import org.jetbrains.annotations.Nullable;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

 
public class AxonSearchBox extends EditBox {

     
    public static final int PADDING_X = 8;
     
    public static final int ICON_SPACE = 16;

    private final Font font;
    private Component placeholder;
    private int frameX;
    private int frameY;
    private int frameWidth;
    private int frameHeight;
    private boolean iconVisible = true;
    private boolean clearButtonEnabled = true;
    private boolean editable = true;

    public AxonSearchBox(Font font, int x, int y, int width, int height, Component placeholder) {
        super(font, 0, 0, 0, AxonTheme.FONT_HEIGHT, placeholder);
        this.font = font;
        this.placeholder = placeholder;
        setBordered(false);
        setTextColor(AxonTheme.TEXT_PRIMARY);
        setTextColorUneditable(AxonTheme.TEXT_MUTED);
        setMaxLength(128);
        setFrame(x, y, width, height);
    }

     
    public AxonSearchBox(Font font, int x, int y, int width, Component placeholder) {
        this(font, x, y, width, AxonTheme.CONTROL_HEIGHT, placeholder);
    }

     
    public void setFrame(int x, int y, int width, int height) {
        this.frameX = x;
        this.frameY = y;
        this.frameWidth = width;
        this.frameHeight = height;
        setX(x + PADDING_X);
        setY(y + (height - AxonTheme.FONT_HEIGHT) / 2);
        setWidth(Math.max(0, width - 2 * PADDING_X - (iconVisible ? ICON_SPACE : 0)));
    }

     
    public AxonSearchBox setIconVisible(boolean iconVisible) {
        this.iconVisible = iconVisible;
        setFrame(frameX, frameY, frameWidth, frameHeight);
        return this;
    }

    public boolean isIconVisible() {
        return iconVisible;
    }

     
    public AxonSearchBox setClearButtonEnabled(boolean enabled) {
        this.clearButtonEnabled = enabled;
        return this;
    }

    public boolean isClearButtonEnabled() {
        return clearButtonEnabled;
    }

     
    public boolean isClearButtonVisible() {
        return clearButtonEnabled && iconVisible && editable && isVisible() && !getValue().isEmpty();
    }

     
    public void clear() {
        setValue("");
    }

    @Override
    public void setEditable(boolean editable) {
        super.setEditable(editable);
        this.editable = editable;
    }

     
    public AxonSearchBox onQueryChanged(Consumer<String> listener) {
        setResponder(listener);
        return this;
    }

    @Nullable
    private java.util.function.Predicate<String> filter;

     
    public void setFilter(@Nullable java.util.function.Predicate<String> filter) {
        this.filter = filter;
    }

    @Override
    public void insertText(String input) {
        String before = getValue();
        int cursor = getCursorPosition();
        super.insertText(input);
        rejectIfFiltered(before, cursor);
    }

    @Override
    public void deleteChars(int dir) {
        String before = getValue();
        int cursor = getCursorPosition();
        super.deleteChars(dir);
        rejectIfFiltered(before, cursor);
    }

    private void rejectIfFiltered(String before, int cursor) {
        if (filter != null && !getValue().equals(before) && !filter.test(getValue())) {
            setValue(before);
            setCursorPosition(cursor);
            setHighlightPos(cursor);
        }
    }

    public Component getPlaceholder() {
        return placeholder;
    }

    public void setPlaceholder(Component placeholder) {
        this.placeholder = placeholder;
    }

    public int getFrameX() {
        return frameX;
    }

    public int getFrameY() {
        return frameY;
    }

    public int getFrameWidth() {
        return frameWidth;
    }

    public int getFrameHeight() {
        return frameHeight;
    }

     

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return isVisible() && active && inFrame(mouseX, mouseY);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (isClearButtonVisible() && inIconSlot(mouseX, mouseY)) {
            clear();
            return;
        }
        super.onClick(event, doubleClick);
    }

    private boolean inIconSlot(double mouseX, double mouseY) {
        int slotX = frameX + frameWidth - PADDING_X - ICON_SPACE / 2 - 4;
        return mouseX >= slotX && mouseX < frameX + frameWidth && mouseY >= frameY && mouseY < frameY + frameHeight;
    }

    private boolean inFrame(double mouseX, double mouseY) {
        return mouseX >= frameX && mouseY >= frameY && mouseX < frameX + frameWidth && mouseY < frameY + frameHeight;
    }

     

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        if (!isVisible()) {
            return;
        }
         
        AxonDrawHelper.drawTextFieldSprite(graphics, frameX, frameY, frameWidth, frameHeight, isFocused());

        super.extractWidgetRenderState(graphics);

        if (getValue().isEmpty() && !isFocused() && placeholder != null) {
            String text = AxonDrawHelper.ellipsize(font, placeholder.getString(), getWidth());
            AxonDrawHelper.drawText(graphics, font, text, getX(), getY(), AxonTheme.TEXT_MUTED);
        }

        if (iconVisible) {
            int iconX = frameX + frameWidth - PADDING_X - 8;
            int iconY = frameY + (frameHeight - 8) / 2;
            if (isClearButtonVisible()) {
                boolean clearHovered = inIconSlot(mouseX, mouseY);
                drawClearGlyph(graphics, iconX, iconY, clearHovered ? AxonTheme.TEXT_PRIMARY : AxonTheme.TEXT_SECONDARY);
            } else {
                drawMagnifier(graphics, iconX, iconY, isFocused() ? AxonTheme.TEXT_SECONDARY : AxonTheme.TEXT_MUTED);
            }
        }
    }

     
    private static void drawClearGlyph(GuiGraphicsExtractor graphics, int x, int y, int color) {
        for (int i = 0; i < 7; i++) {
            graphics.fill(x + i, y + i, x + i + 1, y + i + 1, color);
            graphics.fill(x + 6 - i, y + i, x + 7 - i, y + i + 1, color);
        }
    }

     
    private static void drawMagnifier(GuiGraphicsExtractor graphics, int x, int y, int color) {
        AxonDrawHelper.drawRoundedPanel(graphics, x, y, 6, 6, 0, color, 1);
        graphics.fill(x + 5, y + 5, x + 7, y + 7, color);
        graphics.fill(x + 6, y + 6, x + 8, y + 8, color);
    }
}
