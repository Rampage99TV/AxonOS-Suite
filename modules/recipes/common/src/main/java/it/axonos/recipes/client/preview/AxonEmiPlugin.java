package it.axonos.recipes.client.preview;

import dev.emi.emi.api.EmiDragDropHandler;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import it.axonos.core.client.gui.AxonDrawHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.List;


@EmiEntrypoint
public final class AxonEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {
        registry.addRecipeDecorator((recipe, widgets) -> {
            if (ViewerEditScreen.canEdit()) {

                widgets.add(new PencilWidget(recipe, widgets.getWidth() - ViewerEditScreen.PENCIL_SIZE, 0));
            }
        });
        registry.addDragDropHandler(ViewerEditScreen.class, new DropHandler());

        registry.addScreenBoundsProvider(ViewerEditScreen.class, screen -> {
            Rect2i area = screen.guiArea();
            return new Bounds(area.getX(), area.getY(), area.getWidth(), area.getHeight());
        });
    }


    private static final class PencilWidget extends Widget {
        private final Bounds bounds;
        @Nullable
        private final ResourceLocation id;
        @Nullable
        private final RecipeHolder<?> holder;

        PencilWidget(EmiRecipe recipe, int x, int y) {
            this.bounds = new Bounds(x, y, ViewerEditScreen.PENCIL_SIZE, ViewerEditScreen.PENCIL_SIZE);
            this.id = recipe.getId();
            RecipeHolder<?> backing;
            try {
                backing = recipe.getBackingRecipe();
            } catch (RuntimeException e) {
                backing = null;
            }
            this.holder = backing;
        }

        private boolean editable() {
            return ViewerEditScreen.isEditable(id, holder);
        }

        @Override
        public Bounds getBounds() {
            return bounds;
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            ViewerEditScreen.drawPencilButton(graphics, bounds.x(), bounds.y(), bounds.contains(mouseX, mouseY), editable());
        }

        @Override
        public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
            return ViewerEditScreen.pencilTooltip(id, editable()).stream().map(PencilWidget::line).toList();
        }

        private static ClientTooltipComponent line(Component text) {
            return ClientTooltipComponent.create(text.getVisualOrderText());
        }

        @Override
        public boolean mouseClicked(int mouseX, int mouseY, int button) {
            if (!editable()) {
                return false;
            }
            ResourceLocation target = id;
            RecipeHolder<?> backing = holder;
            Minecraft.getInstance().execute(() -> ViewerEditScreen.open(target, backing));
            return true;
        }
    }


    private static final class DropHandler implements EmiDragDropHandler<ViewerEditScreen> {

        private static final int DROP_TARGET = 0x8822BB33;


        @Nullable
        private static JsonSlotMapper.Kind kind(EmiStack stack) {
            if (stack.isEmpty()) {
                return null;
            }
            Object key = stack.getKey();
            return key instanceof Item ? JsonSlotMapper.Kind.ITEM : key instanceof Fluid ? JsonSlotMapper.Kind.FLUID : JsonSlotMapper.Kind.OTHER;
        }

        @Nullable
        private static EmiStack first(EmiIngredient ingredient) {
            List<EmiStack> stacks = ingredient.getEmiStacks();
            return stacks.isEmpty() ? null : stacks.get(0);
        }

        @Override
        public boolean dropStack(ViewerEditScreen screen, EmiIngredient ingredient, int x, int y) {
            EmiStack stack = first(ingredient);
            JsonSlotMapper.Kind kind = stack != null ? kind(stack) : null;
            if (kind == null) {
                return false;
            }
            for (ViewerEditScreen.DropTarget target : screen.dropTargets(kind)) {
                if (target.area().contains(x, y)) {
                    screen.drop(target, kind, stack.getId().toString());
                    return true;
                }
            }
            return false;
        }

        @Override
        public void render(ViewerEditScreen screen, EmiIngredient dragged, GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            EmiStack stack = first(dragged);
            JsonSlotMapper.Kind kind = stack != null ? kind(stack) : null;
            if (kind == null) {
                return;
            }
            for (ViewerEditScreen.DropTarget target : screen.dropTargets(kind)) {
                Rect2i r = target.area();
                AxonDrawHelper.fill(graphics, r.getX(), r.getY(), r.getWidth(), r.getHeight(), DROP_TARGET);
            }
        }
    }
}
