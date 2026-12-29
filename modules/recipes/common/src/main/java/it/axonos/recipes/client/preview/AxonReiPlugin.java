package it.axonos.recipes.client.preview;

import net.minecraft.client.input.MouseButtonEvent;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.REIRuntime;
import me.shedaniel.rei.api.client.gui.DisplayRenderer;
import me.shedaniel.rei.api.client.gui.drag.DraggableStack;
import me.shedaniel.rei.api.client.gui.drag.DraggableStackVisitor;
import me.shedaniel.rei.api.client.gui.drag.DraggedAcceptorResult;
import me.shedaniel.rei.api.client.gui.drag.DraggingContext;
import me.shedaniel.rei.api.client.gui.widgets.Tooltip;
import me.shedaniel.rei.api.client.gui.widgets.WidgetWithBounds;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.ButtonArea;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategoryView;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

 
public class AxonReiPlugin implements REIClientPlugin {

    @Override
    public void registerDisplays(DisplayRegistry registry) {
         
        for (CategoryRegistry.CategoryConfiguration<?> config : CategoryRegistry.getInstance()) {
            addPencil(config);
        }
    }

    private static <T extends Display> void addPencil(CategoryRegistry.CategoryConfiguration<T> config) {
        config.registerExtension((display, category, last) -> new DisplayCategoryView<>() {
            @Override
            public DisplayRenderer getDisplayRenderer(T d) {
                return last.getDisplayRenderer(d);
            }

            @Override
            public List<Widget> setupDisplay(T d, Rectangle bounds) {
                List<Widget> widgets = new ArrayList<>(last.setupDisplay(d, bounds));
                if (ViewerEditScreen.canEdit()) {
                    widgets.add(pencil(d, bounds, config.getPlusButtonArea().orElseGet(ButtonArea::defaultArea)));
                }
                return widgets;
            }
        });
    }

    private static Widget pencil(Display display, Rectangle bounds, ButtonArea plusArea) {
        Identifier id = display.getDisplayLocation().orElse(null);
        Rectangle plus = plusArea.get(bounds);
        int size = ViewerEditScreen.PENCIL_SIZE;
        return new PencilWidget(id, new Rectangle(plus.x + (plus.width - size) / 2, plus.y - size - 2, size, size));
    }

     
    private static final class PencilWidget extends WidgetWithBounds {
        @Nullable
        private final Identifier id;
        private final Rectangle bounds;

        PencilWidget(@Nullable Identifier id, Rectangle bounds) {
            this.id = id;
            this.bounds = bounds;
        }

        private boolean editable() {
            return ViewerEditScreen.isEditable(id, null);
        }

        @Override
        public Rectangle getBounds() {
            return bounds;
        }

        @Override
        public void render(me.shedaniel.rei.api.client.gui.compat.GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            boolean hovered = containsMouse(mouseX, mouseY);
            ViewerEditScreen.drawPencilButton(graphics, bounds.x, bounds.y, hovered, editable());
            if (hovered && editable()) {
                ViewerEditScreen.hoverPencil(new Rect2i(bounds.x, bounds.y, bounds.width, bounds.height), this::open);
            }
            if (hovered) {
                Tooltip.create(new Point(mouseX, mouseY), ViewerEditScreen.pencilTooltip(id, editable())).queue();
            }
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
            if (button != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT || !containsMouse(mouseX, mouseY) || !editable()) {
                return false;
            }
            open();
            return true;
        }

        private void open() {
            Identifier target = id;
            Minecraft.getInstance().execute(() ->
                ViewerEditScreen.open(target, null, REIRuntime.getInstance().getPreviousContainerScreen()));
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of();
        }
    }

    @Override
    public void registerScreens(ScreenRegistry registry) {
        registry.registerDraggableStackVisitor(new DropVisitor());
        registry.exclusionZones().register(ViewerEditScreen.class, screen -> List.of(DropVisitor.rect(screen.guiArea())));
    }

     
    private static final class DropVisitor implements DraggableStackVisitor<Screen> {

        @Override
        public <R extends Screen> boolean isHandingScreen(R screen) {
            return screen instanceof ViewerEditScreen;
        }

        @Nullable
        private static JsonSlotMapper.Kind kind(EntryStack<?> stack) {
            if (stack.isEmpty()) {
                return null;
            }
            return stack.getType() == VanillaEntryTypes.ITEM ? JsonSlotMapper.Kind.ITEM
                : stack.getType() == VanillaEntryTypes.FLUID ? JsonSlotMapper.Kind.FLUID : JsonSlotMapper.Kind.OTHER;
        }

        @Override
        public Stream<BoundsProvider> getDraggableAcceptingBounds(DraggingContext<Screen> context, DraggableStack stack) {
            JsonSlotMapper.Kind kind = kind(stack.getStack());
            if (kind == null || !(context.getScreen() instanceof ViewerEditScreen screen)) {
                return Stream.empty();
            }
            return screen.dropTargets(kind).stream().map(t -> BoundsProvider.ofRectangle(rect(t.area())));
        }

        @Override
        public DraggedAcceptorResult acceptDraggedStack(DraggingContext<Screen> context, DraggableStack stack) {
            EntryStack<?> entry = stack.getStack();
            JsonSlotMapper.Kind kind = kind(entry);
            if (kind == null || !(context.getScreen() instanceof ViewerEditScreen screen)) {
                return DraggedAcceptorResult.PASS;
            }
            int x = context.getCurrentPosition().x;
            int y = context.getCurrentPosition().y;
            for (ViewerEditScreen.DropTarget target : screen.dropTargets(kind)) {
                if (target.area().contains(x, y)) {
                    screen.drop(target, kind, entry.getIdentifier().toString());
                    return DraggedAcceptorResult.CONSUMED;
                }
            }
            return DraggedAcceptorResult.PASS;
        }

        private static Rectangle rect(Rect2i r) {
            return new Rectangle(r.getX(), r.getY(), r.getWidth(), r.getHeight());
        }
    }
}
