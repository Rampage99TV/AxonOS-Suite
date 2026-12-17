package it.axonos.recipes.client.screen;

import net.minecraft.client.input.MouseButtonEvent;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.recipes.data.CustomRecipeEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.platform.InputConstants;

 
public class RecipeGridWidget extends AbstractWidget {

     
    public static final int OUTPUT = 9;
    private static final int GAP = 4;
    private static final int ARROW_SPACE = 32;
    private static final int TOGGLE = 9;

     
    public interface Host {
        CustomRecipeEntry entry();

        int accentColor();

         
        void openPicker(int slot);

         
        void clearSlot(int slot);

         
        void cycleTag(int slot);

         
        void changeCount(int delta);
    }

    private final Host host;
    private final int slotSize;

    public RecipeGridWidget(int x, int y, int slotSize, Host host) {
        super(x, y, preferredWidth(slotSize), preferredHeight(slotSize), Component.literal("Recipe grid"));
        this.slotSize = slotSize;
        this.host = host;
    }

    public static int preferredWidth(int slotSize) {
        return 3 * slotSize + 2 * GAP + ARROW_SPACE + outputSize(slotSize);
    }

    public static int preferredHeight(int slotSize) {
        return 3 * slotSize + 2 * GAP;
    }

    private static int outputSize(int slotSize) {
        return slotSize + 8;
    }

    private boolean crafting() {
        return host.entry().getKind().isCrafting();
    }

     

    private int slotX(int slot) {
        if (!crafting()) {
            return getX() + slotSize + GAP;
        }
        return getX() + (slot % 3) * (slotSize + GAP);
    }

    private int slotY(int slot) {
        if (!crafting()) {
            return getY() + slotSize + GAP;
        }
        return getY() + (slot / 3) * (slotSize + GAP);
    }

    private int outputX() {
        return getX() + 3 * slotSize + 2 * GAP + ARROW_SPACE;
    }

    private int outputY() {
        return getY() + (height - outputSize(slotSize)) / 2;
    }

     
    public int slotAt(double mouseX, double mouseY) {
        int out = outputSize(slotSize);
        if (inside(mouseX, mouseY, outputX(), outputY(), out, out)) {
            return OUTPUT;
        }
        int slots = host.entry().slotCount();
        for (int i = 0; i < slots; i++) {
            if (inside(mouseX, mouseY, slotX(i), slotY(i), slotSize, slotSize)) {
                return i;
            }
        }
        return -1;
    }

     
    public boolean isOverToggle(int slot, double mouseX, double mouseY) {
        if (slot < 0 || slot >= host.entry().slotCount() || host.entry().getIngredient(slot).isEmpty()) {
            return false;
        }
        return inside(mouseX, mouseY, slotX(slot) + slotSize - TOGGLE - 1, slotY(slot) + 1, TOGGLE, TOGGLE);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

     

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (!active || !visible) {
            return false;
        }
        int slot = slotAt(mouseX, mouseY);
        if (slot < 0) {
            return false;
        }
        playDownSound(Minecraft.getInstance().getSoundManager());
        if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
            host.clearSlot(slot);
        } else if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            if (slot != OUTPUT && (isOverToggle(slot, mouseX, mouseY)
                || (Minecraft.getInstance().hasShiftDown() && !host.entry().getIngredient(slot).isEmpty()))) {
                host.cycleTag(slot);
            } else {
                host.openPicker(slot);
            }
        } else {
            return false;
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (crafting() && slotAt(mouseX, mouseY) == OUTPUT && scrollY != 0) {
            host.changeCount(scrollY > 0 ? 1 : -1);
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
        CustomRecipeEntry entry = host.entry();
        int hovered = isHovered() ? slotAt(mouseX, mouseY) : -1;
        int accent = host.accentColor();

        for (int i = 0; i < entry.slotCount(); i++) {
            String ingredient = entry.getIngredient(i);
            int x = slotX(i);
            int y = slotY(i);
            boolean tag = CustomRecipeEntry.isTag(ingredient);
            int border = !IngredientView.isResolvable(ingredient) ? AxonTheme.STATUS_CONFLICT
                : tag ? accent
                : hovered == i ? AxonTheme.BORDER_FOCUS : AxonTheme.BORDER_SUBTLE;
            AxonDrawHelper.drawPanel(graphics, x, y, slotSize, slotSize, hovered == i ? AxonTheme.BG_HOVER : AxonTheme.BG_ELEVATED, border);
            ItemStack stack = IngredientView.displayStack(ingredient);
            if (!stack.isEmpty()) {
                AxonDrawHelper.drawItem(graphics, stack, x + (slotSize - 16) / 2, y + (slotSize - 16) / 2);
            }
            if (!ingredient.isEmpty()) {
                drawTagToggle(graphics, font, x + slotSize - TOGGLE - 1, y + 1, tag, accent,
                    hovered == i && isOverToggle(i, mouseX, mouseY));
            }
        }

        drawArrow(graphics, getX() + 3 * slotSize + 2 * GAP + GAP, getY() + height / 2, ARROW_SPACE - 2 * GAP);

        int out = outputSize(slotSize);
        int ox = outputX();
        int oy = outputY();
        String result = entry.getResult();
        boolean resultValid = result.isEmpty() || IngredientView.isResolvable(result);
        int border = !resultValid ? AxonTheme.STATUS_CONFLICT : hovered == OUTPUT ? accent : AxonTheme.BORDER_FOCUS;
        AxonDrawHelper.drawPanel(graphics, ox, oy, out, out, hovered == OUTPUT ? AxonTheme.BG_HOVER : AxonTheme.BG_ELEVATED, border);
        ItemStack stack = IngredientView.displayStack(result);
        if (!stack.isEmpty()) {
            AxonDrawHelper.drawItem(graphics, stack, ox + (out - 16) / 2, oy + (out - 16) / 2);
            if (crafting()) {
                String count = String.valueOf(entry.getCount());
                int badgeW = AxonDrawHelper.badgeWidth(font, count);
                 
                int bx = ox + out - badgeW - 1;
                int by = oy + out - AxonTheme.BADGE_HEIGHT - 1;
                AxonDrawHelper.aboveItems(graphics, () -> AxonDrawHelper.drawBadge(graphics, font, count, bx, by,
                    AxonTheme.TEXT_SECONDARY, false));
            }
        } else {
            AxonDrawHelper.drawCenteredText(graphics, font, "?", ox + out / 2, oy + (out - AxonTheme.FONT_HEIGHT) / 2, AxonTheme.TEXT_MUTED);
        }
    }

    private static void drawTagToggle(GuiGraphicsExtractor graphics, Font font, int x, int y, boolean on, int accent, boolean hot) {
        int background = on ? accent : hot ? AxonTheme.BG_HOVER : AxonTheme.BG_SURFACE;
        AxonDrawHelper.aboveItems(graphics, () -> {
            AxonDrawHelper.drawPanel(graphics, x, y, TOGGLE, TOGGLE, background, on ? accent : AxonTheme.BORDER_FOCUS);
            AxonDrawHelper.drawText(graphics, font, "#", x + 2, y + 1, on ? AxonTheme.TEXT_PRIMARY : AxonTheme.TEXT_SECONDARY);
        });
    }

     
    private static void drawArrow(GuiGraphicsExtractor graphics, int x, int centerY, int length) {
        int color = AxonTheme.TEXT_SECONDARY;
        AxonDrawHelper.fill(graphics, x, centerY - 1, length - 2, 2, color);
        for (int i = 0; i < 4; i++) {
            int hx = x + length - 6 + i;
            AxonDrawHelper.fill(graphics, hx, centerY - 4 + i, 1, 8 - 2 * i, color);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, Component.literal("Recipe grid, output " + host.entry().getResult()));
    }
}
