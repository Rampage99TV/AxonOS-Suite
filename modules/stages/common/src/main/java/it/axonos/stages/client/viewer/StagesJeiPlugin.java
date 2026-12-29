package it.axonos.stages.client.viewer;

import it.axonos.stages.AxonStagesCommon;
import it.axonos.stages.client.ClientRecipes;
import it.axonos.stages.client.Machines;
import it.axonos.stages.client.gui.StageIcons;
import it.axonos.stages.model.StageDefinition;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.category.extensions.IRecipeCategoryDecorator;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.runtime.IRecipesGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.List;


@JeiPlugin
public final class StagesJeiPlugin implements IModPlugin {

    private static final int SIZE = StageIcons.LOCK_SIZE;
    private static final int STEP = SIZE + 2;
    private static final int STACKED_HEIGHT = 9 + 3 * STEP;

    private static boolean mouseWasDown;

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(AxonStagesCommon.MOD_ID, "recipe_locks");
    }

    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        registration.getJeiHelpers().getAllRecipeTypes().forEach(type -> addDecorator(registration, type));
    }

    private static <T> void addDecorator(IAdvancedRegistration registration, RecipeType<T> type) {
        registration.addRecipeCategoryDecorator(type, new LockDecorator<>());
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        Machines.setViewer(collector -> runtime.getRecipeManager().createRecipeCategoryLookup().get().toList()
            .forEach(category -> collect(runtime.getRecipeManager(), category, collector)));
    }

    @Override
    public void onRuntimeUnavailable() {
        Machines.setViewer(null);
    }

    private static <T> void collect(IRecipeManager manager, IRecipeCategory<T> category, Machines.Collector collector) {
        try {
            List<Item> machines = manager.createRecipeCatalystLookup(category.getRecipeType()).get(VanillaTypes.ITEM_STACK)
                .map(ItemStack::getItem).distinct().toList();
            if (!machines.isEmpty()) {
                manager.createRecipeLookup(category.getRecipeType()).get()
                    .forEach(recipe -> ClientRecipes.find(recipe, idOf(recipe, category)).ifPresent(known -> collector.add(known, machines)));
            }
        } catch (RuntimeException e) {
            AxonStagesCommon.LOGGER.debug("JEI category {} did not list its machines", category.getRecipeType().getUid(), e);
        }
    }

    @Nullable
    private static <T> ResourceLocation idOf(T recipe, IRecipeCategory<T> category) {
        try {
            ResourceLocation id = category.getRegistryName(recipe);
            if (id != null) {
                return id;
            }
        } catch (RuntimeException e) {
            AxonStagesCommon.LOGGER.debug("JEI category {} has no recipe id", category.getRecipeType().getUid());
        }
        return recipe instanceof RecipeHolder<?> holder ? holder.id() : null;
    }

    private static final class LockDecorator<T> implements IRecipeCategoryDecorator<T> {

        private static int x(IRecipeCategory<?> category) {
            return category.getWidth() + 6 + (category.getHeight() >= STACKED_HEIGHT ? 0 : STEP);
        }

        private static int y(IRecipeCategory<?> category) {
            int height = category.getHeight();
            if (height >= STACKED_HEIGHT) {
                return height - STACKED_HEIGHT;
            }
            return height >= 39 ? height - 9 : height - 9 - STEP;
        }

        @Override
        public void draw(T recipe, IRecipeCategory<T> category, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            Minecraft minecraft = Minecraft.getInstance();
            if (!(minecraft.screen instanceof IRecipesGui)) {
                return;
            }
            RecipeLocks.Shown shown = RecipeLocks.of(recipe, idOf(recipe, category), category.getRecipeType().getUid());
            List<StageDefinition> missing = shown.missing();
            boolean assignable = shown.canAssign();
            if (missing.isEmpty() && !assignable) {
                return;
            }
            int x = x(category);
            int y = y(category);
            boolean hovered = mouseX >= x && mouseX < x + SIZE && mouseY >= y && mouseY < y + SIZE;
            StageIcons.drawLockButton(graphics, x, y, !missing.isEmpty(), hovered && assignable);
            boolean down = GLFW.glfwGetMouseButton(minecraft.getWindow().getWindow(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            if (hovered) {
                if (down && !mouseWasDown && assignable) {
                    RecipeLocks.open(shown, minecraft.screen);
                }
                mouseWasDown = down;
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 400);
                graphics.renderComponentTooltip(minecraft.font, RecipeLocks.tooltip(missing, assignable), (int) mouseX, (int) mouseY);
                graphics.pose().popPose();
            } else if (!down) {
                mouseWasDown = false;
            }
        }
    }
}
