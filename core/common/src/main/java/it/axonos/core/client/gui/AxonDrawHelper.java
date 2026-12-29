package it.axonos.core.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static it.axonos.core.client.gui.AxonTheme.BADGE_HEIGHT;
import static it.axonos.core.client.gui.AxonTheme.BG_ELEVATED;
import static it.axonos.core.client.gui.AxonTheme.BORDER_SUBTLE;
import static it.axonos.core.client.gui.AxonTheme.CORNER_RADIUS;
import static it.axonos.core.client.gui.AxonTheme.CORNER_RADIUS_LARGE;
import static it.axonos.core.client.gui.AxonTheme.FONT_HEIGHT;
import static it.axonos.core.client.gui.AxonTheme.GRID;
import static it.axonos.core.client.gui.AxonTheme.LARGE_PANEL_MIN_SIZE;

 
public final class AxonDrawHelper {

    private AxonDrawHelper() {
    }

     

     
    public static void drawPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int background, int border) {
        drawRoundedPanel(graphics, x, y, width, height, background, border, panelRadius(width, height));
    }

     
    public static int panelRadius(int width, int height) {
        return Math.min(width, height) >= LARGE_PANEL_MIN_SIZE ? CORNER_RADIUS_LARGE : CORNER_RADIUS;
    }

     
    public static int effectiveRadius(int width, int height, int radius) {
        return Math.max(0, Math.min(radius, Math.min(width, height) / 2));
    }

     
    public static int edgeInset(int width, int height) {
        return effectiveRadius(width, height, panelRadius(width, height));
    }

     
    public static void drawRoundedPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int background, int border,
                                        int radius) {
        if (width <= 0 || height <= 0) {
            return;
        }
        boolean hasBackground = (background >>> 24) != 0;
        boolean hasBorder = (border >>> 24) != 0;
        if (!hasBackground && !hasBorder) {
            return;
        }
        int r = effectiveRadius(width, height, radius);
        if (r == 0) {
            if (hasBackground) {
                graphics.fill(x, y, x + width, y + height, background);
            }
            if (hasBorder) {
                graphics.outline(x, y, width, height, border);
            }
            return;
        }

        int s = guiScale();
         
        int px = x * s;
        int py = y * s;
        int pw = width * s;
        int ph = height * s;
        int pr = r * s;
        int pb = hasBorder ? s : 0;

        graphics.pose().pushMatrix();
        graphics.pose().scale(1.0F / s, 1.0F / s);
        GuiGraphicsExtractor out = graphics;

         
        if (hasBackground) {
            quad(out, px + pr, py + pb, px + pw - pr, py + pr, background);               
            quad(out, px + pr, py + ph - pr, px + pw - pr, py + ph - pb, background);     
            quad(out, px + pb, py + pr, px + pw - pb, py + ph - pr, background);          
        }
        if (hasBorder) {
            quad(out, px + pr, py, px + pw - pr, py + pb, border);                        
            quad(out, px + pr, py + ph - pb, px + pw - pr, py + ph, border);              
            quad(out, px, py + pr, px + pb, py + ph - pr, border);                        
            quad(out, px + pw - pb, py + pr, px + pw, py + ph - pr, border);              
        }

         
        CornerMask mask = cornerMask(pr, pb);
        for (int row = 0; row < pr; row++) {
            int top = py + row;
            int bottom = py + ph - 1 - row;
            if (hasBackground) {
                byte[] fillCoverage = hasBorder ? mask.innerFill : mask.outer;
                cornerRow(out, fillCoverage, pr, row, px, px + pw, top, bottom, background);
            }
            if (hasBorder) {
                cornerRow(out, mask.ring, pr, row, px, px + pw, top, bottom, border);
            }
        }

        graphics.pose().popMatrix();
    }

     
    private static void cornerRow(GuiGraphicsExtractor out, byte[] coverage, int pr, int row, int left, int right,
                                  int top, int bottom, int color) {
        int base = row * pr;
        int col = 0;
        while (col < pr) {
            int value = coverage[base + col];
            int end = col + 1;
            while (end < pr && coverage[base + end] == value) {
                end++;
            }
            if (value > 0) {
                int c = scaleAlpha(color, value);
                 
                quad(out, left + col, top, left + end, top + 1, c);
                quad(out, right - end, top, right - col, top + 1, c);
                quad(out, left + col, bottom, left + end, bottom + 1, c);
                quad(out, right - end, bottom, right - col, bottom + 1, c);
            }
            col = end;
        }
    }

    private static void quad(GuiGraphicsExtractor out, int x1, int y1, int x2, int y2, int color) {
        if (x2 <= x1 || y2 <= y1) {
            return;
        }
        out.fill(x1, y1, x2, y2, color);
    }

     
    private static int scaleAlpha(int color, int coverage) {
        if (coverage >= SAMPLES) {
            return color;
        }
        int alpha = (color >>> 24) * coverage / SAMPLES;
        return alpha << 24 | (color & 0x00FFFFFF);
    }

     
    private static int guiScale() {
        double scale = Minecraft.getInstance().getWindow().getGuiScale();
        return Math.max(1, (int) Math.round(scale));
    }

     
    private static final int SAMPLES_PER_AXIS = 4;
    private static final int SAMPLES = SAMPLES_PER_AXIS * SAMPLES_PER_AXIS;
    private static final Map<Long, CornerMask> CORNER_MASKS = new HashMap<>();

     
    private record CornerMask(byte[] outer, byte[] innerFill, byte[] ring) {
    }

    private static CornerMask cornerMask(int pr, int pb) {
        return CORNER_MASKS.computeIfAbsent((long) pr << 32 | pb, key -> buildCornerMask(pr, pb));
    }

    private static CornerMask buildCornerMask(int pr, int pb) {
        byte[] outer = new byte[pr * pr];
        byte[] innerFill = new byte[pr * pr];
        byte[] ring = new byte[pr * pr];
        double rOuter = pr;
        double rInner = Math.max(0, pr - pb);
        double rFill = Math.max(0, pr - pb / 2.0);
        for (int row = 0; row < pr; row++) {
            for (int col = 0; col < pr; col++) {
                int inOuter = 0;
                int inInner = 0;
                int inFill = 0;
                for (int sy = 0; sy < SAMPLES_PER_AXIS; sy++) {
                    for (int sx = 0; sx < SAMPLES_PER_AXIS; sx++) {
                        double dx = pr - (col + (sx + 0.5) / SAMPLES_PER_AXIS);
                        double dy = pr - (row + (sy + 0.5) / SAMPLES_PER_AXIS);
                        double d = Math.sqrt(dx * dx + dy * dy);
                        if (d <= rOuter) {
                            inOuter++;
                        }
                        if (d <= rInner) {
                            inInner++;
                        }
                        if (d <= rFill) {
                            inFill++;
                        }
                    }
                }
                int i = row * pr + col;
                outer[i] = (byte) inOuter;
                innerFill[i] = (byte) inFill;
                ring[i] = (byte) (inOuter - inInner);
            }
        }
        return new CornerMask(outer, innerFill, ring);
    }

     
    public static void drawSharpPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int background, int border) {
        drawRoundedPanel(graphics, x, y, width, height, background, border, 0);
    }

     
    public static void drawPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        drawPanel(graphics, x, y, width, height, BG_ELEVATED, BORDER_SUBTLE);
    }

     
    public static void drawHLine(GuiGraphicsExtractor graphics, int x, int y, int width, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
    }

     
    public static void drawVLine(GuiGraphicsExtractor graphics, int x, int y, int height, int color) {
        graphics.fill(x, y, x + 1, y + height, color);
    }

     
    public static void fill(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + height, color);
    }

     
    public static void aboveItems(GuiGraphicsExtractor graphics, Runnable drawing) {
        graphics.nextStratum();
        drawing.run();
    }

     

     
    public static void drawItem(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y) {
        graphics.item(stack, x, y);
    }

     
    public static void drawItemTexture(GuiGraphicsExtractor graphics, String name, int x, int y) {
        Identifier texture = Identifier.withDefaultNamespace("textures/item/" + name + ".png");
        withBlend(() -> graphics.blit(GuiPipeline.TEXTURED, texture, x, y, 0.0F, 0.0F, 16, 16, 16, 16));
    }


    public static void drawItemWithCount(GuiGraphicsExtractor graphics, Font font, ItemStack stack, int x, int y) {
        graphics.item(stack, x, y);
        graphics.itemDecorations(font, stack, x, y);
    }

     
    public static void drawSquare(GuiGraphicsExtractor graphics, int x, int y, int size, int color) {
        drawRoundedPanel(graphics, x, y, size, size, color, 0, CORNER_RADIUS);
    }

     
    public static void drawDot(GuiGraphicsExtractor graphics, int x, int y, int size, int color) {
        graphics.fill(x, y, x + size, y + size, color);
    }

     
    public static void fillRounded(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        drawRoundedPanel(graphics, x, y, width, height, color, 0, CORNER_RADIUS);
    }

     

     
    public static int drawText(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int color) {
        graphics.text(font, text, x, y, color, true);
        return x + font.width(text);
    }

     
    public static int drawText(GuiGraphicsExtractor graphics, Font font, FormattedCharSequence line, int x, int y, int color) {
        graphics.text(font, line, x, y, color, true);
        return x + font.width(line);
    }

     
    public static int drawFlatText(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int color) {
        graphics.text(font, text, x, y, color, false);
        return x + font.width(text);
    }

     
    public static void drawCenteredText(GuiGraphicsExtractor graphics, Font font, String text, int centerX, int y, int color) {
        graphics.text(font, text, centerX - font.width(text) / 2, y, color, true);
    }

     
    public static float pixelPerfectTextScale(Font font, String text, int maxWidth, float minScale) {
        int textWidth = font.width(text);
        if (textWidth <= maxWidth) {
            return 1F;
        }
        int guiScale = Math.max(1, (int) Math.round(Minecraft.getInstance().getWindow().getGuiScale()));
        for (int k = guiScale - 1; k >= 1; k--) {
            float scale = (float) k / guiScale;
            if (scale < minScale) {
                break;
            }
            if (textWidth * scale <= maxWidth) {
                return scale;
            }
        }
        return 0F;
    }

     
    public static float drawCenteredTextFit(GuiGraphicsExtractor graphics, Font font, String text, int centerX, int centerY,
                                            int maxWidth, int color) {
        float scale = pixelPerfectTextScale(font, text, maxWidth, 0.5F);
        if (scale >= 1F) {
            drawCenteredText(graphics, font, text, centerX, centerY - FONT_HEIGHT / 2, color);
            return 1F;
        }
        String label = text;
        if (scale <= 0F) {
            scale = pixelPerfectTextScale(font, "...", maxWidth, 0.5F);
            if (scale <= 0F) {
                return 0F;
            }
            label = ellipsize(font, text, (int) (maxWidth / scale));
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(centerX, centerY);
        graphics.pose().scale(scale, scale);
        graphics.text(font, label, -font.width(label) / 2, -FONT_HEIGHT / 2, color, true);
        graphics.pose().popMatrix();
        return scale;
    }

     
    public static String ellipsize(Font font, String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String dots = "...";
        int available = maxWidth - font.width(dots);
        if (available <= 0) {
            return "";
        }
        return font.plainSubstrByWidth(text, available) + dots;
    }

     
    public static boolean drawFittedText(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int maxWidth, int color,
                                         int mouseX, int mouseY) {
        String fitted = ellipsize(font, text, maxWidth);
        drawText(graphics, font, fitted, x, y, color);
        boolean truncated = !fitted.equals(text);
        if (truncated && isInside(mouseX, mouseY, x, y - 1, maxWidth, FONT_HEIGHT + 2)
            && graphics.containsPointInScissor(mouseX, mouseY)) {
            showTooltip(graphics, List.of(Component.literal(text)));
        }
        return truncated;
    }

     
    public static boolean isInside(double px, double py, int x, int y, int width, int height) {
        return px >= x && px < x + width && py >= y && py < y + height;
    }

     
    public static void showTooltip(GuiGraphicsExtractor graphics, List<Component> lines) {
        Minecraft minecraft = Minecraft.getInstance();
        if (lines.isEmpty()) {
            return;
        }
        List<FormattedCharSequence> wrapped = new ArrayList<>();
        for (Component line : lines) {
            wrapped.addAll(minecraft.font.split(line, TOOLTIP_WIDTH));
        }
        var window = minecraft.getWindow();
        int mouseX = (int) minecraft.mouseHandler.getScaledXPos(window);
        int mouseY = (int) minecraft.mouseHandler.getScaledYPos(window);
        graphics.setTooltipForNextFrame(minecraft.font, wrapped, DefaultTooltipPositioner.INSTANCE, mouseX, mouseY, true);
    }

     
    public static final int TOOLTIP_WIDTH = 240;

     

     
    public static int badgeWidth(Font font, String label) {
        return font.width(label) + 2 * GRID;
    }

     
    public static int drawBadge(GuiGraphicsExtractor graphics, Font font, String label, int x, int y, int color, boolean filled) {
        int width = badgeWidth(font, label);
        int textY = y + (BADGE_HEIGHT - FONT_HEIGHT) / 2;
        graphics.fill(x, y, x + width, y + BADGE_HEIGHT, filled ? 0xA0000000 : 0x60000000);
        drawText(graphics, font, label, x + GRID, textY, color);
        return width;
    }

     
    public static int drawBadge(GuiGraphicsExtractor graphics, Font font, String label, int x, int y, int color) {
        return drawBadge(graphics, font, label, x, y, color, true);
    }

     
    public static String statusLabel(String status) {
        String trimmed = status.trim();
        if (trimmed.isEmpty()) {
            return trimmed;
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

     
    public static int statusBadgeWidth(Font font, String status) {
        return badgeWidth(font, statusLabel(status));
    }

     
    public static int drawStatusBadge(GuiGraphicsExtractor graphics, Font font, String status, int x, int y, int color, boolean filled) {
        return drawBadge(graphics, font, statusLabel(status), x, y, color, filled);
    }

     

    private static final Identifier BUTTON = Identifier.withDefaultNamespace("widget/button");
    private static final Identifier BUTTON_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/button_highlighted");
    private static final Identifier BUTTON_DISABLED = Identifier.withDefaultNamespace("widget/button_disabled");
    private static final Identifier TEXT_FIELD = Identifier.withDefaultNamespace("widget/text_field");
    private static final Identifier TEXT_FIELD_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/text_field_highlighted");
    private static final Identifier SCROLLER = Identifier.withDefaultNamespace("widget/scroller");
    private static final Identifier SCROLLER_BACKGROUND = Identifier.withDefaultNamespace("widget/scroller_background");
    private static final Identifier CHECKBOX = Identifier.withDefaultNamespace("widget/checkbox");
    private static final Identifier CHECKBOX_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/checkbox_highlighted");
    private static final Identifier CHECKBOX_SELECTED = Identifier.withDefaultNamespace("widget/checkbox_selected");
    private static final Identifier CHECKBOX_SELECTED_HIGHLIGHTED =
        Identifier.withDefaultNamespace("widget/checkbox_selected_highlighted");
    private static final Identifier TAB = Identifier.withDefaultNamespace("widget/tab");
    private static final Identifier TAB_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/tab_highlighted");
    private static final Identifier TAB_SELECTED = Identifier.withDefaultNamespace("widget/tab_selected");
    private static final Identifier TAB_SELECTED_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/tab_selected_highlighted");
    private static final Identifier MENU_LIST_BACKGROUND = Identifier.withDefaultNamespace("textures/gui/menu_list_background.png");
     
    private static final Identifier INWORLD_HEADER_SEPARATOR = Identifier.withDefaultNamespace("textures/gui/inworld_header_separator.png");
    private static final Identifier INWORLD_FOOTER_SEPARATOR = Identifier.withDefaultNamespace("textures/gui/inworld_footer_separator.png");
    private static final Identifier INWORLD_MENU_LIST_BACKGROUND =
        Identifier.withDefaultNamespace("textures/gui/inworld_menu_list_background.png");

     
    public static void drawButtonSprite(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean active, boolean highlighted) {
        Identifier sprite = !active ? BUTTON_DISABLED : highlighted ? BUTTON_HIGHLIGHTED : BUTTON;
        withBlend(() -> graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, width, height));
    }

     
    public static void drawTextFieldSprite(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean focused) {
        withBlend(() -> graphics.blitSprite(GuiPipeline.TEXTURED, focused ? TEXT_FIELD_HIGHLIGHTED : TEXT_FIELD, x, y, width, height));
    }

     
    public static void drawScrollbar(GuiGraphicsExtractor graphics, int x, int y, int height, int thumbY, int thumbHeight) {
        withBlend(() -> {
            graphics.blitSprite(GuiPipeline.TEXTURED, SCROLLER_BACKGROUND, x, y, SCROLLBAR_WIDTH, height);
            graphics.blitSprite(GuiPipeline.TEXTURED, SCROLLER, x, thumbY, SCROLLBAR_WIDTH, thumbHeight);
        });
    }

     
    public static final int SCROLLBAR_WIDTH = 6;

     
    public static void drawCheckbox(GuiGraphicsExtractor graphics, int x, int y, boolean selected, boolean highlighted) {
        Identifier sprite = selected ? highlighted ? CHECKBOX_SELECTED_HIGHLIGHTED : CHECKBOX_SELECTED
            : highlighted ? CHECKBOX_HIGHLIGHTED : CHECKBOX;
        withBlend(() -> graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, CHECKBOX_SIZE, CHECKBOX_SIZE));
    }

     
    public static final int CHECKBOX_SIZE = 17;

     
    public static void drawTabSprite(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean selected, boolean highlighted) {
        Identifier sprite = selected ? highlighted ? TAB_SELECTED_HIGHLIGHTED : TAB_SELECTED
            : highlighted ? TAB_HIGHLIGHTED : TAB;
        withBlend(() -> graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, width, height));
    }

     
    public static void drawHeaderSeparator(GuiGraphicsExtractor graphics, int x, int y, int width) {
        Identifier texture = inWorld() ? INWORLD_HEADER_SEPARATOR : Screen.HEADER_SEPARATOR;
        withBlend(() -> graphics.blit(GuiPipeline.TEXTURED, texture, x, y, 0.0F, 0.0F, width, 2, 32, 2));
    }

     
    public static void drawFooterSeparator(GuiGraphicsExtractor graphics, int x, int y, int width) {
        Identifier texture = inWorld() ? INWORLD_FOOTER_SEPARATOR : Screen.FOOTER_SEPARATOR;
        withBlend(() -> graphics.blit(GuiPipeline.TEXTURED, texture, x, y, 0.0F, 0.0F, width, 2, 32, 2));
    }

     
    public static void drawListBackground(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        Identifier texture = inWorld() ? INWORLD_MENU_LIST_BACKGROUND : MENU_LIST_BACKGROUND;
        withBlend(() -> graphics.blit(GuiPipeline.TEXTURED, texture, x, y, x, y, width, height, 32, 32));
    }

     
    public static void drawContainerPanel(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        graphics.fill(x + 1, y, x + w - 1, y + h, 0xFF000000);
        graphics.fill(x, y + 1, x + w, y + h - 1, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        graphics.fill(x + 1, y + 1, x + w - 2, y + 3, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + 3, y + h - 2, 0xFFFFFFFF);
        graphics.fill(x + 2, y + h - 3, x + w - 1, y + h - 1, 0xFF555555);
        graphics.fill(x + w - 3, y + 2, x + w - 1, y + h - 1, 0xFF555555);
    }

     
    public static void drawSlot(GuiGraphicsExtractor graphics, int x, int y, int size, boolean highlighted) {
        graphics.fill(x, y, x + size, y + size, 0xFF8B8B8B);
        graphics.fill(x, y, x + size - 1, y + 1, 0xFF373737);
        graphics.fill(x, y, x + 1, y + size - 1, 0xFF373737);
        graphics.fill(x + 1, y + size - 1, x + size, y + size, 0xFFFFFFFF);
        graphics.fill(x + size - 1, y + 1, x + size, y + size, 0xFFFFFFFF);
        if (highlighted) {
            graphics.fill(x + 1, y + 1, x + size - 1, y + size - 1, 0x80FFFFFF);
        }
    }

    private static boolean inWorld() {
        return Minecraft.getInstance().level != null;
    }

     
    private static void withBlend(Runnable drawing) {
        drawing.run();
    }

     

     
    public static void enableScissor(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.enableScissor(x, y, x + Math.max(0, width), y + Math.max(0, height));
    }

     
    public static void disableScissor(GuiGraphicsExtractor graphics) {
        graphics.disableScissor();
    }

     
    public static void clipped(GuiGraphicsExtractor graphics, int x, int y, int width, int height, Runnable drawing) {
        enableScissor(graphics, x, y, width, height);
        try {
            drawing.run();
        } finally {
            disableScissor(graphics);
        }
    }
}
