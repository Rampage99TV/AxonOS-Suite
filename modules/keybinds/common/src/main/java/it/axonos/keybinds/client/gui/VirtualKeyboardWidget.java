package it.axonos.keybinds.client.gui;

import net.minecraft.client.input.MouseButtonEvent;
import com.mojang.blaze3d.platform.InputConstants;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.keybinds.client.KeybindSettings;
import it.axonos.keybinds.client.KeyboardLayout;
import it.axonos.keybinds.client.KeyboardLayout.Language;
import it.axonos.keybinds.client.KeyboardLayout.Size;
import it.axonos.keybinds.client.KeyboardLayout.KeyCap;
import it.axonos.keybinds.model.KeybindConflictIndex;
import it.axonos.keybinds.model.KeybindEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

 
public class VirtualKeyboardWidget extends AbstractWidget {

     
    private static final int PAD = 8;
     
    private static final int TOOLTIP_LINES = 10;

    private static final int BAR_H = 14;

    private static final int BAR_GAP = 4;

    private final int accentColor;
    private final Supplier<KeybindConflictIndex> index;
    private final Supplier<List<InputConstants.Key>> selectedKeys;
    private final Supplier<Predicate<InputConstants.Key>> focus;
    @Nullable
    private Consumer<InputConstants.Key> onKeyClick;
    @Nullable
    private Runnable onLayoutChange;

     
    private float unitW;
    private float unitH;
    private int originX;
    private int originY;
    private int gap;
    private List<KeyCap> keys = List.of();
    private Size size = Size.TKL;
    private int sizeButtonX;
    private int languageButtonX;
    private int sizeButtonW;
    private int languageButtonW;
    private int barY;
    private String sizeText = "";
    private String languageText = "";

    private static final float MIN_FULL_UNIT = 20F;

     
    public VirtualKeyboardWidget(int x, int y, int width, int height, int accentColor,
                                 Supplier<KeybindConflictIndex> index, Supplier<List<InputConstants.Key>> selectedKeys,
                                 Supplier<Predicate<InputConstants.Key>> focus) {
        super(x, y, width, height, Component.literal("Virtual keyboard"));
        this.accentColor = accentColor;
        this.index = index;
        this.selectedKeys = selectedKeys;
        this.focus = focus;
    }

    public VirtualKeyboardWidget onKeyClick(@Nullable Consumer<InputConstants.Key> listener) {
        this.onKeyClick = listener;
        return this;
    }

    public VirtualKeyboardWidget onLayoutChange(@Nullable Runnable listener) {
        this.onLayoutChange = listener;
        return this;
    }

     
    public static int preferredHeight(int width) {
        float availW = width - 2F * PAD;
        Size size = resolveSize(availW, Float.MAX_VALUE);
        float unit = availW / size.widthUnits();
        return Math.round(unit * size.heightUnits()) + 2 * PAD + BAR_H + BAR_GAP;
    }

    private static Size resolveSize(float availW, float availH) {
        Size chosen = KeybindSettings.get().keyboardSize();
        if (chosen != null) {
            return chosen;
        }
        float unit = Math.min(availW / Size.FULL.widthUnits(), availH / Size.FULL.heightUnits() * 1.6F);
        return unit >= MIN_FULL_UNIT ? Size.FULL : Size.TKL;
    }

    private static Language resolveLanguage() {
        Language chosen = KeybindSettings.get().keyboardLanguage();
        return chosen != null ? chosen : Language.forMinecraftLanguage(Minecraft.getInstance().options.languageCode);
    }

    private void layout() {
        float availW = width - 2F * PAD;
        float availH = height - 2F * PAD - BAR_H - BAR_GAP;
        size = resolveSize(availW, availH);
        keys = KeyboardLayout.keys(size, resolveLanguage());
        float widthUnits = size.widthUnits();
        float heightUnits = size.heightUnits();
        layoutBar();
        unitW = availW / widthUnits;
        unitH = availH / heightUnits;
         
        unitH = Math.min(unitH, unitW);
        unitW = Math.min(unitW, unitH * 1.6F);
        gap = unitW >= 28 ? 4 : 2;
        int usedW = Math.round(unitW * widthUnits);
        int usedH = Math.round(unitH * heightUnits);
        originX = getX() + (width - usedW) / 2;
        originY = getY() + PAD + BAR_H + BAR_GAP + Math.max(0, Math.round(availH) - usedH) / 2;
    }

    private void layoutBar() {
        Font font = Minecraft.getInstance().font;
        KeybindSettings settings = KeybindSettings.get();
        Size chosenSize = settings.keyboardSize();
        Language chosenLanguage = settings.keyboardLanguage();
        sizeText = "Layout: " + (chosenSize == null ? "Auto" : chosenSize.label());
        languageText = "Language: " + (chosenLanguage == null ? "Auto" : chosenLanguage.label());
        int available = width - 2 * PAD;
        if (font.width(sizeText) + font.width(languageText) + 28 > available) {
            sizeText = chosenSize == null ? "Auto" : chosenSize.label();
            languageText = chosenLanguage == null ? "Auto" : chosenLanguage.code();
        }
        sizeButtonW = font.width(sizeText) + 12;
        languageButtonW = font.width(languageText) + 12;
        barY = getY() + PAD;
        languageButtonX = getX() + width - PAD - languageButtonW;
        sizeButtonX = languageButtonX - 4 - sizeButtonW;
    }

    private boolean overSizeButton(double mouseX, double mouseY) {
        return AxonDrawHelper.isInside(mouseX, mouseY, sizeButtonX, barY, sizeButtonW, BAR_H);
    }

    private boolean overLanguageButton(double mouseX, double mouseY) {
        return AxonDrawHelper.isInside(mouseX, mouseY, languageButtonX, barY, languageButtonW, BAR_H);
    }

    private static <E extends Enum<E>> E next(E current, E[] values) {
        if (current == null) {
            return values[0];
        }
        int index = current.ordinal() + 1;
        return index < values.length ? values[index] : null;
    }

    private int capX(KeyCap cap) {
        return originX + Math.round(cap.x() * unitW);
    }

    private int capY(KeyCap cap) {
        return originY + Math.round(cap.y() * unitH);
    }

    private int capW(KeyCap cap) {
        return Math.round((cap.x() + cap.w()) * unitW) - Math.round(cap.x() * unitW) - gap;
    }

    private int capH(KeyCap cap) {
        return Math.round((cap.y() + cap.h()) * unitH) - Math.round(cap.y() * unitH) - gap;
    }

    @Nullable
    private KeyCap capAt(double mouseX, double mouseY) {
        for (KeyCap cap : keys) {
            if (AxonDrawHelper.isInside(mouseX, mouseY, capX(cap), capY(cap), capW(cap), capH(cap))) {
                return cap;
            }
        }
        return null;
    }

     

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        layout();
        if (overSizeButton(mouseX, mouseY) || overLanguageButton(mouseX, mouseY)) {
            KeybindSettings settings = KeybindSettings.get();
            if (overSizeButton(mouseX, mouseY)) {
                settings.setKeyboardSize(next(settings.keyboardSize(), Size.values()));
            } else {
                settings.setKeyboardLanguage(next(settings.keyboardLanguage(), Language.values()));
            }
            if (onLayoutChange != null) {
                onLayoutChange.run();
            }
            return;
        }
        KeyCap cap = capAt(mouseX, mouseY);
        if (cap != null && onKeyClick != null) {
            onKeyClick.accept(cap.key());
        }
    }

     

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        layout();
        Font font = Minecraft.getInstance().font;
        KeybindConflictIndex idx = index.get();
        List<InputConstants.Key> selected = selectedKeys.get();
        Predicate<InputConstants.Key> focused = focus.get();

        AxonDrawHelper.drawPanel(graphics, getX(), getY(), width, height, AxonTheme.BG_ELEVATED, 0);

        drawBar(graphics, Minecraft.getInstance().font, mouseX, mouseY);
        KeyCap hovered = isHovered() ? capAt(mouseX, mouseY) : null;
        for (KeyCap cap : keys) {
            drawCap(graphics, font, idx, cap, selected.contains(cap.key()), cap == hovered,
                focused != null && !focused.test(cap.key()));
        }
        if (hovered != null) {
            showKeyTooltip(graphics, idx, hovered);
        }
    }

    private void drawCap(GuiGraphicsExtractor graphics, Font font, KeybindConflictIndex idx, KeyCap cap, boolean selected,
                         boolean hovered, boolean dimmed) {
        int x = capX(cap);
        int y = capY(cap);
        int w = capW(cap);
        int h = capH(cap);
        InputConstants.Key key = cap.key();
        int count = idx.countOn(key);
        boolean conflict = idx.isConflicting(key);

         
         
        int text;
        boolean enabled = true;
        if (dimmed && !selected) {
            enabled = false;
            text = conflict ? AxonTheme.withAlpha(AxonTheme.STATUS_CONFLICT, 0xAA) : AxonTheme.TEXT_SECONDARY;
            conflict = false;
        } else if (selected) {
            text = 0xFFFFFF55;
        } else if (conflict) {
            text = AxonTheme.STATUS_CONFLICT;
        } else if (count == 0) {
            text = AxonTheme.STATUS_OK;
        } else {
            text = AxonTheme.TEXT_PRIMARY;
        }
        AxonDrawHelper.drawButtonSprite(graphics, x, y, w, h, enabled, hovered || selected);

        int centerX = x + w / 2;
        int labelMax = w - 4;
        String label = font.width(cap.label()) <= labelMax ? cap.label() : KeyboardLayout.shortLabel(cap.label());
        AxonDrawHelper.drawCenteredTextFit(graphics, font, label, centerX, y + h / 2, labelMax, text);
        if (conflict && h >= 12 && w >= 14) {
             
            String n = String.valueOf(count);
            AxonDrawHelper.drawCenteredTextFit(graphics, font, n, x + w - 4, y + 4, 6, AxonTheme.STATUS_CONFLICT);
        }
    }

    private void drawBar(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
        boolean overSize = isHovered() && overSizeButton(mouseX, mouseY);
        boolean overLanguage = isHovered() && overLanguageButton(mouseX, mouseY);
        AxonDrawHelper.drawButtonSprite(graphics, sizeButtonX, barY, sizeButtonW, BAR_H, true, overSize);
        AxonDrawHelper.drawCenteredTextFit(graphics, font, sizeText, sizeButtonX + sizeButtonW / 2, barY + BAR_H / 2,
            sizeButtonW - 4, AxonTheme.TEXT_PRIMARY);
        AxonDrawHelper.drawButtonSprite(graphics, languageButtonX, barY, languageButtonW, BAR_H, true, overLanguage);
        AxonDrawHelper.drawCenteredTextFit(graphics, font, languageText, languageButtonX + languageButtonW / 2,
            barY + BAR_H / 2, languageButtonW - 4, AxonTheme.TEXT_PRIMARY);
        if (overSize) {
            Size chosen = KeybindSettings.get().keyboardSize();
            AxonDrawHelper.showTooltip(graphics, List.of(
                Component.literal("Keyboard layout: " + size.label()).withStyle(ChatFormatting.WHITE),
                Component.literal(chosen == null ? "Auto: 100% when there is room, otherwise TKL" : "Click to change")
                    .withStyle(ChatFormatting.GRAY)));
        } else if (overLanguage) {
            Language chosen = KeybindSettings.get().keyboardLanguage();
            AxonDrawHelper.showTooltip(graphics, List.of(
                Component.literal("Key labels: " + resolveLanguage().label()).withStyle(ChatFormatting.WHITE),
                Component.literal(chosen == null ? "Auto: follows the Minecraft language" : "Click to change")
                    .withStyle(ChatFormatting.GRAY)));
        }
    }

    private void showKeyTooltip(GuiGraphicsExtractor graphics, KeybindConflictIndex idx, KeyCap cap) {
        InputConstants.Key key = cap.key();
        List<KeybindEntry> entries = idx.entriesOn(key);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(key.getDisplayName().getString()).withStyle(ChatFormatting.WHITE));
        if (entries.isEmpty()) {
            lines.add(Component.literal("Free: no action bound").withStyle(ChatFormatting.GREEN));
        }
        for (int i = 0; i < Math.min(TOOLTIP_LINES, entries.size()); i++) {
            KeybindEntry entry = entries.get(i);
            lines.add(Component.literal(entry.label() + "  ")
                .withStyle(entry.hasConflict() ? ChatFormatting.RED : ChatFormatting.GRAY)
                .append(Component.literal(entry.modName()).withStyle(ChatFormatting.DARK_GRAY)));
        }
        if (entries.size() > TOOLTIP_LINES) {
            lines.add(Component.literal("+" + (entries.size() - TOOLTIP_LINES) + " more").withStyle(ChatFormatting.DARK_GRAY));
        }
        AxonDrawHelper.showTooltip(graphics, lines);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }
}
