package it.axonos.recipes.client.preview;

import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.widgets.Slot;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

 
final class ReiPreviewProvider implements PreviewProvider {

    private Map<Identifier, Display> byId;

    @Override
    public String name() {
        return "REI";
    }

    @Override
    public boolean supportsLive() {
        return true;
    }

    @Override
    public void invalidate() {
        byId = null;
    }

    @Override
    @Nullable
    public RecipePreview create(Identifier id, @Nullable RecipeHolder<?> live) {
        try {
            DisplayRegistry registry = DisplayRegistry.getInstance();
            if (live != null) {
                Collection<Display> displays = registry.tryFillDisplay(live);
                if (!displays.isEmpty()) {
                    RecipePreview preview = preview(displays.iterator().next());
                    if (preview != null) {
                        return preview;
                    }
                }
            }
            if (byId == null) {
                Map<Identifier, Display> ids = new HashMap<>();
                registry.getAll().values().forEach(list -> list.forEach(display ->
                    display.getDisplayLocation().ifPresent(location -> ids.putIfAbsent(location, display))));
                byId = ids;
            }
            Display display = byId.get(id);
            return display != null ? preview(display) : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Nullable
    private static RecipePreview preview(Display display) {
        CategoryRegistry.CategoryConfiguration<?> config = CategoryRegistry.getInstance().get(display.getCategoryIdentifier());
        if (config == null) {
            return null;
        }
        DisplayCategory category = config.getCategory();
        int w = category.getDisplayWidth(display);
        int h = category.getDisplayHeight();
        List<Widget> widgets = category.setupDisplay(display, new Rectangle(0, 0, w, h));
        return new ReiPreview(w, h, widgets);
    }

    private record ReiPreview(int width, int height, List<Widget> widgets) implements RecipePreview {

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            me.shedaniel.rei.api.client.gui.compat.GuiGraphics compat = me.shedaniel.rei.api.client.gui.compat.GuiGraphics.of(graphics);
            if (compat != graphics) {
                compat.pose().set(graphics.pose());
            }
            for (Widget widget : widgets) {
                widget.render(compat, mouseX, mouseY, partialTick);
            }
        }

        @Override
        public List<PreviewSlot> slots() {
            List<PreviewSlot> slots = new ArrayList<>();
            for (Widget widget : widgets) {
                if (!(widget instanceof Slot slot) || slot.getNoticeMark() == Slot.UN_MARKED) {
                    continue;
                }
                List<ItemStack> items = new ArrayList<>();
                boolean other = false;
                for (EntryStack<?> entry : slot.getEntries()) {
                    if (entry.isEmpty()) {
                        continue;
                    }
                    if (entry.getType() == VanillaEntryTypes.ITEM) {
                        items.add(entry.castValue());
                    } else {
                        other = true;
                    }
                }
                Rectangle r = slot.getBounds();
                slots.add(new PreviewSlot(slot.getNoticeMark() == Slot.OUTPUT, items, List.of(), other && items.isEmpty() ? List.of("?") : List.of(),
                    r.x, r.y, r.width, r.height));
            }
            return slots;
        }
    }
}
