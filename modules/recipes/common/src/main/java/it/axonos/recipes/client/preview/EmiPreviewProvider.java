package it.axonos.recipes.client.preview;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;


final class EmiPreviewProvider implements PreviewProvider {

    @Override
    public String name() {
        return "EMI";
    }

    @Override
    public boolean supportsLive() {
        return false;
    }

    @Override
    @Nullable
    public RecipePreview create(ResourceLocation id, @Nullable RecipeHolder<?> live) {
        try {
            EmiRecipe recipe = EmiApi.getRecipeManager().getRecipe(id);
            if (recipe == null) {
                return null;
            }
            int w = recipe.getDisplayWidth();
            int h = recipe.getDisplayHeight();
            List<Widget> widgets = new ArrayList<>();
            recipe.addWidgets(new WidgetHolder() {
                @Override
                public int getWidth() {
                    return w;
                }

                @Override
                public int getHeight() {
                    return h;
                }

                @Override
                public <T extends Widget> T add(T widget) {
                    widgets.add(widget);
                    return widget;
                }
            });
            return new EmiPreview(w, h, widgets, recipe.getOutputs());
        } catch (RuntimeException e) {
            return null;
        }
    }

    private record EmiPreview(int width, int height, List<Widget> widgets, List<EmiStack> outputs) implements RecipePreview {

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            for (Widget widget : widgets) {
                widget.render(graphics, mouseX, mouseY, partialTick);
            }
        }

        @Override
        public List<PreviewSlot> slots() {
            List<PreviewSlot> slots = new ArrayList<>();
            for (Widget widget : widgets) {
                if (!(widget instanceof SlotWidget slot)) {
                    continue;
                }
                List<ItemStack> items = new ArrayList<>();
                boolean other = false;
                boolean output = false;
                for (EmiStack stack : slot.getStack().getEmiStacks()) {
                    if (stack.isEmpty()) {
                        continue;
                    }
                    output |= outputs.stream().anyMatch(o -> o.isEqual(stack));
                    ItemStack item = stack.getItemStack();
                    if (!item.isEmpty()) {
                        items.add(item);
                    } else {
                        other = true;
                    }
                }
                Bounds b = slot.getBounds();
                slots.add(new PreviewSlot(output, items, List.of(), other && items.isEmpty() ? List.of("?") : List.of(),
                    b.x(), b.y(), b.width(), b.height()));
            }
            return slots;
        }
    }
}
