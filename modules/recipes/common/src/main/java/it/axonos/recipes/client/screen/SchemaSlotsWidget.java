package it.axonos.recipes.client.screen;

import net.minecraft.client.input.MouseButtonEvent;
import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.core.util.AxonRegistryHelper;
import it.axonos.recipes.schema.SlotModel;
import it.axonos.recipes.schema.SlotSpec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;

 
public class SchemaSlotsWidget extends AbstractWidget {

     
    public interface Host {
        void openSlotPicker(SlotModel model, int index);

         
        void slotsChanged();

        int accentColor();
    }

    public static final int SLOT = 20;
    private static final int GAP = 4;

    private final SlotModel model;
    private final Host host;

    public SchemaSlotsWidget(int x, int y, int width, SlotModel model, Host host) {
        super(x, y, width, heightFor(width, model), Component.literal(model.spec().label()));
        this.model = model;
        this.host = host;
    }

    private static int slotsShown(SlotModel model) {
        return model.size() + (model.canAdd() ? 1 : 0);
    }

    private static int perRow(int width) {
        return Math.max(1, (width + GAP) / (SLOT + GAP));
    }

     
    public static int heightFor(int width, SlotModel model) {
        int rows = Math.max(1, (slotsShown(model) + perRow(width) - 1) / perRow(width));
        return rows * SLOT + (rows - 1) * GAP;
    }

    private int slotAt(double mouseX, double mouseY) {
        int per = perRow(width);
        for (int i = 0; i < slotsShown(model); i++) {
            int sx = getX() + (i % per) * (SLOT + GAP);
            int sy = getY() + (i / per) * (SLOT + GAP);
            if (AxonDrawHelper.isInside(mouseX, mouseY, sx, sy, SLOT, SLOT)) {
                return i;
            }
        }
        return -1;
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
            if (slot < model.size()) {
                model.remove(slot);
                host.slotsChanged();
            }
            return true;
        }
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            if (Minecraft.getInstance().hasShiftDown() && slot < model.size() && model.spec().allowsTags()) {
                cycleTag(slot);
            } else {
                host.openSlotPicker(model, slot);
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int slot = slotAt(mouseX, mouseY);
        if (slot < 0 || slot >= model.size() || scrollY == 0) {
            return false;
        }
        int dir = scrollY > 0 ? 1 : -1;
        if (Minecraft.getInstance().hasControlDown() && model.spec().hasChance()) {
            model.addChance(slot, dir * 0.05F);
        } else if (model.isFluid(slot)) {
            model.addCount(slot, dir * (Minecraft.getInstance().hasShiftDown() ? 500 : 50));
        } else {
            model.addCount(slot, dir * (Minecraft.getInstance().hasShiftDown() ? 8 : 1));
        }
        return true;
    }

     
    private void cycleTag(int slot) {
        String value = model.get(slot);
        if (value.isEmpty() || SlotView.isFluid(value) || value.equals(SlotModel.UNKNOWN)) {
            return;
        }
        List<Item> items = IngredientView.items(value);
        if (items.isEmpty()) {
            return;
        }
        String base = AxonRegistryHelper.itemId(items.get(0)).toString();
        List<TagKey<Item>> tags = AxonRegistryHelper.tagsOf(new ItemStack(items.get(0)));
        if (tags.isEmpty()) {
            return;
        }
        int current = -1;
        for (int i = 0; i < tags.size(); i++) {
            if (value.equals(SlotModel.TAG_PREFIX + tags.get(i).location())) {
                current = i;
            }
        }
        model.set(slot, current + 1 < tags.size() ? SlotModel.TAG_PREFIX + tags.get(current + 1).location() : base);
    }

     

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        Font font = Minecraft.getInstance().font;
        int per = perRow(width);
        int hovered = isHovered() ? slotAt(mouseX, mouseY) : -1;
        int accent = host.accentColor();
        for (int i = 0; i < slotsShown(model); i++) {
            int sx = getX() + (i % per) * (SLOT + GAP);
            int sy = getY() + (i / per) * (SLOT + GAP);
            boolean add = i >= model.size();
            String value = add ? "" : model.get(i);
            boolean tag = value.startsWith(SlotModel.TAG_PREFIX) || value.startsWith(SlotModel.FLUID_PREFIX + SlotModel.TAG_PREFIX);
            int border = i == hovered ? accent : !SlotView.isResolvable(value) ? AxonTheme.STATUS_CONFLICT
                : tag ? accent : AxonTheme.BORDER_FOCUS;
            AxonDrawHelper.drawPanel(graphics, sx, sy, SLOT, SLOT, i == hovered ? AxonTheme.BG_HOVER : AxonTheme.BG_ELEVATED, border);
            if (add) {
                AxonDrawHelper.drawCenteredText(graphics, font, "+", sx + SLOT / 2, sy + (SLOT - AxonTheme.FONT_HEIGHT) / 2 + 1,
                    AxonTheme.TEXT_MUTED);
                continue;
            }
            AxonDrawHelper.drawItem(graphics, SlotView.displayStack(value), sx + 2, sy + 2);
            int count = model.count(i);
            float chance = model.chance(i);
            AxonDrawHelper.aboveItems(graphics, () -> {
                SlotView.amountLabel(value, count).ifPresent(label -> AxonDrawHelper.drawText(graphics, font, label,
                    sx + SLOT - 1 - font.width(label), sy + SLOT - AxonTheme.FONT_HEIGHT, AxonTheme.TEXT_PRIMARY));
                if (chance < 1F) {
                    AxonDrawHelper.drawText(graphics, font, Math.round(chance * 100) + "%", sx + 1, sy + 1, AxonTheme.STATUS_WARN);
                }
            });
        }
        if (hovered >= 0) {
            AxonDrawHelper.showTooltip(graphics, tooltip(hovered));
        }
    }

    private List<Component> tooltip(int slot) {
        List<Component> lines = new ArrayList<>();
        SlotSpec spec = model.spec();
        if (slot >= model.size()) {
            lines.add(Component.literal("Add to " + spec.label()));
            lines.add(Component.literal("Left: pick").withColor(AxonTheme.TEXT_SECONDARY));
            return lines;
        }
        String value = model.get(slot);
        if (value.isEmpty()) {
            lines.add(Component.literal(spec.label() + ": empty"));
        } else {
            lines.add(Component.literal(SlotView.displayName(value)));
            lines.add(Component.literal(value).withColor(AxonTheme.TEXT_MUTED));
            int count = model.count(slot);
            if (count >= 0) {
                lines.add(Component.literal((SlotView.isFluid(value) ? "Amount: " + count + " mB" : "Count: " + count))
                    .withColor(AxonTheme.TEXT_SECONDARY));
            }
            if (spec.hasChance()) {
                lines.add(Component.literal("Chance: " + Math.round(model.chance(slot) * 100) + "%").withColor(AxonTheme.TEXT_SECONDARY));
            }
        }
        StringBuilder help = new StringBuilder("Left: pick  Right: ").append(spec.isList() ? "remove" : "clear");
        if (spec.allowsTags()) {
            help.append("  Shift+click: cycle tags");
        }
        if (model.count(slot) >= 0) {
            help.append("  Wheel: ").append(SlotView.isFluid(value) ? "amount" : "count");
        }
        if (spec.hasChance()) {
            help.append("  Ctrl+wheel: chance");
        }
        lines.add(Component.literal(help.toString()).withColor(AxonTheme.TEXT_SECONDARY));
        return lines;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }
}
