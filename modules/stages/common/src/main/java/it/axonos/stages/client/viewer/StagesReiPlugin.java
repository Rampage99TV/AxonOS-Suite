package it.axonos.stages.client.viewer;

import com.mojang.blaze3d.platform.InputConstants;
import it.axonos.stages.client.ClientRecipes;
import it.axonos.stages.client.Machines;
import it.axonos.stages.client.gui.StageIcons;
import it.axonos.stages.model.StageDefinition;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.DisplayRenderer;
import me.shedaniel.rei.api.client.gui.compat.GuiGraphics;
import me.shedaniel.rei.api.client.gui.widgets.Tooltip;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.WidgetWithBounds;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategoryView;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.display.Display;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;


public class StagesReiPlugin implements REIClientPlugin {

    private static final int SIZE = StageIcons.LOCK_SIZE;
    private static final int LEFT_BUTTON = InputConstants.MOUSE_BUTTON_LEFT;

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        for (CategoryRegistry.CategoryConfiguration<?> config : CategoryRegistry.getInstance()) {
            addLock(config);
        }
        Machines.setViewer(StagesReiPlugin::collect);
    }

    private static void collect(Machines.Collector collector) {
        DisplayRegistry.getInstance().getAll().forEach((id, displays) -> {
            List<Item> machines = CategoryRegistry.getInstance().get(id).getWorkstations().stream().flatMap(List::stream)
                .filter(entry -> entry.getValue() instanceof ItemStack).map(entry -> ((ItemStack) entry.getValue()).getItem()).distinct().toList();
            if (!machines.isEmpty()) {
                displays.forEach(display -> ClientRecipes.find(null, display.getDisplayLocation().orElse(null))
                    .ifPresent(known -> collector.add(known, machines)));
            }
        });
    }

    private static <T extends Display> void addLock(CategoryRegistry.CategoryConfiguration<T> config) {
        config.registerExtension((display, category, last) -> new DisplayCategoryView<>() {
            @Override
            public DisplayRenderer getDisplayRenderer(T shown) {
                return last.getDisplayRenderer(shown);
            }

            @Override
            public List<Widget> setupDisplay(T shown, Rectangle bounds) {
                List<Widget> widgets = new ArrayList<>(last.setupDisplay(shown, bounds));
                RecipeLocks.Shown lock = RecipeLocks.of(null, shown.getDisplayLocation().orElse(null), shown.getCategoryIdentifier().getIdentifier());
                if (lock.isVisible()) {
                    int y = bounds.height >= 48 ? bounds.getMaxY() - 44 : bounds.getMaxY() - 29;
                    int x = bounds.height >= 48 ? bounds.getMaxX() - 16 : bounds.getMaxX() - 31;
                    widgets.add(new LockWidget(lock, new Rectangle(x, y, SIZE, SIZE)));
                }
                return widgets;
            }
        });
    }

    private static final class LockWidget extends WidgetWithBounds {

        private final RecipeLocks.Shown lock;
        private final Rectangle bounds;

        private LockWidget(RecipeLocks.Shown lock, Rectangle bounds) {
            this.lock = lock;
            this.bounds = bounds;
        }

        @Override
        public Rectangle getBounds() {
            return bounds;
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            List<StageDefinition> missing = lock.missing();
            boolean assignable = lock.canAssign();
            boolean hovered = containsMouse(mouseX, mouseY);
            StageIcons.drawLockButton(graphics, bounds.x, bounds.y, !missing.isEmpty(), hovered && assignable);
            if (hovered) {
                Tooltip.create(new Point(mouseX, mouseY), RecipeLocks.tooltip(missing, assignable)).queue();
            }
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (event.button() != LEFT_BUTTON || !containsMouse(event.x(), event.y()) || !lock.canAssign()) {
                return false;
            }
            RecipeLocks.open(lock, Minecraft.getInstance().gui.screen());
            return true;
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of();
        }
    }
}
