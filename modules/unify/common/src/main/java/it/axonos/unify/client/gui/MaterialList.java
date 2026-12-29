package it.axonos.unify.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonScrollList;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.core.util.AxonRegistryHelper;
import it.axonos.unify.model.MaterialGroup;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


final class MaterialList extends AxonScrollList<MaterialGroup> {

    interface Choices {

        @Nullable
        String chosen(MaterialGroup group);

        void choose(MaterialGroup group, @Nullable String item, boolean everyForm);

        void showTooltip(GuiGraphicsExtractor graphics, MaterialGroup group, String item);
    }

    static final int ROW = 28;
    static final int CELL = 20;
    private static final int PAD = AxonTheme.GRID;
    private static final Map<String, ItemStack> ICONS = new HashMap<>();

    private final Choices choices;
    private final Map<String, Integer> firstShown = new HashMap<>();
    private int mouseX;
    private int mouseY;

    MaterialList(int x, int y, int width, int height, int accentColor, Choices choices) {
        super(x, y, width, height, ROW, accentColor, (graphics, group, rowX, rowY, rowWidth, rowHeight, hovered, selected) -> { });
        this.choices = choices;
    }

    private int nameWidth() {
        return Math.clamp(width * 2L / 5, 90, 150);
    }

    private int cellsX() {
        return getX() + PAD + nameWidth() + PAD;
    }

    private int cellCapacity() {
        return Math.max(1, (getX() + width - 2 * PAD - SCROLLBAR_SPACE - cellsX()) / CELL);
    }

    private static final int SCROLLBAR_SPACE = AxonDrawHelper.SCROLLBAR_WIDTH + ROW_GAP;

    private boolean overflows(MaterialGroup group) {
        return group.items().size() > cellCapacity();
    }

    private List<String> shownItems(MaterialGroup group) {
        if (!overflows(group)) {
            return group.items();
        }
        int perPage = Math.max(1, cellCapacity() - 1);
        int first = Math.min(firstShown.getOrDefault(group.tag(), 0), group.items().size() - 1);
        return group.items().subList(first, Math.min(group.items().size(), first + perPage));
    }

    static ItemStack icon(String item) {
        return ICONS.computeIfAbsent(item, id -> AxonRegistryHelper.item(id).map(ItemStack::new).orElse(ItemStack.EMPTY));
    }

    @Nullable
    private MaterialGroup groupAt(double x, double y) {
        if (!isMouseOver(x, y)) {
            return null;
        }
        int offset = (int) (y - getY() + getScroll());
        int index = offset / (ROW + ROW_GAP);
        return offset % (ROW + ROW_GAP) >= ROW || index >= getItems().size() ? null : getItems().get(index);
    }

    private void pressed(double x, double y, boolean everyForm) {
        MaterialGroup group = groupAt(x, y);
        if (group == null) {
            return;
        }
        setSelected(group);
        if (x < cellsX()) {
            return;
        }
        int cell = (int) (x - cellsX()) / CELL;
        List<String> shown = shownItems(group);
        if (cell < shown.size()) {
            String item = shown.get(cell);
            choices.choose(group, item.equals(choices.chosen(group)) ? null : item, everyForm);
        } else if (cell == shown.size() && overflows(group)) {
            int next = firstShown.getOrDefault(group.tag(), 0) + shown.size();
            firstShown.put(group.tag(), next >= group.items().size() ? 0 : next);
        }
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        pressed(event.x(), event.y(), event.hasShiftDown());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        MaterialGroup group = getSelected();
        if (active && visible && group != null) {
            int current = group.items().indexOf(choices.chosen(group));
            if (keyCode == InputConstants.KEY_RIGHT || keyCode == InputConstants.KEY_LEFT) {
                int size = group.items().size();
                int next = keyCode == InputConstants.KEY_RIGHT ? (current + 1) % size : (Math.max(current, 0) + size - 1) % size;
                choices.choose(group, group.items().get(next), false);
                return true;
            }
            if (keyCode == InputConstants.KEY_DELETE) {
                choices.choose(group, null, false);
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTick);
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        AxonDrawHelper.clipped(graphics, getX(), getY(), width, height, () -> {
            int stride = ROW + ROW_GAP;
            for (int i = Math.max(0, (int) (getScroll() / stride)); i < getItems().size(); i++) {
                int rowY = getY() + i * stride - (int) getScroll();
                if (rowY >= getY() + height) {
                    break;
                }
                renderRow(graphics, getItems().get(i), rowY);
            }
        });
    }

    private void renderRow(GuiGraphicsExtractor graphics, MaterialGroup group, int rowY) {
        Font font = Minecraft.getInstance().font;
        String chosen = choices.chosen(group);
        AxonDrawHelper.drawFittedText(graphics, font, group.materialName(), getX() + PAD, rowY + 5, nameWidth(), AxonTheme.TEXT_PRIMARY, mouseX, mouseY);
        AxonDrawHelper.drawFittedText(graphics, font, group.formName(), getX() + PAD, rowY + 16, nameWidth(), AxonTheme.TEXT_SECONDARY, mouseX, mouseY);
        List<String> shown = shownItems(group);
        int x = cellsX();
        int y = rowY + (ROW - CELL) / 2;
        for (String item : shown) {
            boolean hovered = isMouseOver(mouseX, mouseY) && AxonDrawHelper.isInside(mouseX, mouseY, x, y, CELL, CELL);
            boolean isChosen = item.equals(chosen);
            if (isChosen) {
                AxonDrawHelper.drawPanel(graphics, x, y, CELL, CELL, AxonTheme.withAlpha(AxonTheme.STATUS_OK, 0x40), AxonTheme.STATUS_OK);
            } else if (hovered) {
                AxonDrawHelper.fill(graphics, x, y, CELL, CELL, AxonTheme.BG_HOVER);
            }
            AxonDrawHelper.drawItem(graphics, icon(item), x + 2, y + 2);
            if (chosen != null && !isChosen) {
                AxonDrawHelper.aboveItems(graphics, dim(graphics, x, y));
            }
            if (hovered) {
                choices.showTooltip(graphics, group, item);
            }
            x += CELL;
        }
        if (overflows(group)) {
            AxonDrawHelper.drawCenteredText(graphics, font, "+" + (group.items().size() - shown.size()), x + CELL / 2,
                y + (CELL - AxonTheme.FONT_HEIGHT) / 2, AxonTheme.TEXT_SECONDARY);
        }
    }

    private static Runnable dim(GuiGraphicsExtractor graphics, int x, int y) {
        return () -> AxonDrawHelper.fill(graphics, x + 1, y + 1, CELL - 2, CELL - 2, AxonTheme.withAlpha(0, 0x90));
    }
}
