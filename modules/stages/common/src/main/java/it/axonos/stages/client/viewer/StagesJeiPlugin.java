package it.axonos.stages.client.viewer;

import it.axonos.stages.AxonStagesCommon;
import it.axonos.stages.client.ClientRecipes;
import it.axonos.stages.client.Machines;
import it.axonos.stages.client.gui.StageIcons;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.buttons.IButtonState;
import mezz.jei.api.gui.buttons.IIconButtonController;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.inputs.IJeiUserInput;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.advanced.IRecipeButtonControllerFactory;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

import java.util.List;


@JeiPlugin
public final class StagesJeiPlugin implements IModPlugin {

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(AxonStagesCommon.MOD_ID, "recipe_locks");
    }

    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        registration.addRecipeButtonFactory(new LockButtons());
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
    private static <T> Identifier idOf(T recipe, IRecipeCategory<T> category) {
        try {
            Identifier id = category.getIdentifier(recipe);
            if (id != null) {
                return id;
            }
        } catch (RuntimeException e) {
            AxonStagesCommon.LOGGER.debug("JEI category {} has no recipe id", category.getRecipeType().getUid());
        }
        return recipe instanceof RecipeHolder<?> holder ? holder.id().identifier() : null;
    }

    private record LockIcon(boolean locked) implements IDrawable {

        @Override
        public int getWidth() {
            return 7;
        }

        @Override
        public int getHeight() {
            return 9;
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, int x, int y) {
            StageIcons.drawPadlock(graphics, x, y, locked);
        }
    }

    private static final class LockButtons implements IRecipeButtonControllerFactory {

        @Override
        public <T> IIconButtonController createButtonController(IRecipeLayoutDrawable<T> layout) {
            return new LockButton(RecipeLocks.of(layout.getRecipe(), idOf(layout.getRecipe(), layout.getRecipeCategory()),
                layout.getRecipeCategory().getRecipeType().getUid()));
        }
    }

    private static final class LockButton implements IIconButtonController {

        private static final LockIcon CLOSED = new LockIcon(true);
        private static final LockIcon OPEN = new LockIcon(false);

        private final RecipeLocks.Shown shown;

        private LockButton(RecipeLocks.Shown shown) {
            this.shown = shown;
        }

        @Override
        public void initState(IButtonState state) {
            updateState(state);
        }

        @Override
        public void updateState(IButtonState state) {
            boolean locked = !shown.missing().isEmpty();
            state.setIcon(locked ? CLOSED : OPEN);
            state.setVisible(locked || shown.canAssign());
            state.setActive(true);
        }

        @Override
        public void getTooltips(ITooltipBuilder tooltip) {
            tooltip.addAll(RecipeLocks.tooltip(shown.missing(), shown.canAssign()));
        }

        @Override
        public boolean onPress(IJeiUserInput input) {
            if (!shown.canAssign()) {
                return false;
            }
            if (!input.isSimulate()) {
                RecipeLocks.open(shown, Minecraft.getInstance().gui.screen());
            }
            return true;
        }
    }
}
