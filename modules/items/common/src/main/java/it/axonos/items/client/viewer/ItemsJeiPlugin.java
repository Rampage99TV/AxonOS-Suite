package it.axonos.items.client.viewer;

import it.axonos.items.AxonItemsCommon;
import it.axonos.items.DisabledItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.runtime.IRecipesGui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;


@JeiPlugin
public final class ItemsJeiPlugin implements IModPlugin {

    private static final String NAME = "JEI";

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(AxonItemsCommon.MOD_ID, "items");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        JeiViewer viewer = new JeiViewer(runtime);
        ItemViewers.add(NAME, viewer);
        viewer.refresh();
    }

    @Override
    public void onRuntimeUnavailable() {
        ItemViewers.remove(NAME);
    }

    private static final class JeiViewer implements ItemViewers.Viewer {

        private final IJeiRuntime runtime;
        private final List<ItemStack> hidden = new ArrayList<>();

        private JeiViewer(IJeiRuntime runtime) {
            this.runtime = runtime;
        }

        @Override
        public ItemStack hovered(Screen screen) {
            ItemStack stack = runtime.getIngredientListOverlay().getIngredientUnderMouse(VanillaTypes.ITEM_STACK);
            if (stack == null) {
                stack = runtime.getBookmarkOverlay().getIngredientUnderMouse(VanillaTypes.ITEM_STACK);
            }
            if (stack == null && screen instanceof IRecipesGui recipes) {
                stack = recipes.getIngredientUnderMouse(VanillaTypes.ITEM_STACK).orElse(null);
            }
            return stack == null ? ItemStack.EMPTY : stack;
        }

        @Override
        public void refresh() {
            List<ItemStack> back = hidden.stream().filter(stack -> !DisabledItems.contains(stack)).toList();
            if (!back.isEmpty()) {
                hidden.removeAll(back);
                runtime.getIngredientManager().addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, back);
            }
            List<ItemStack> gone = runtime.getIngredientManager().getAllIngredients(VanillaTypes.ITEM_STACK).stream()
                .filter(DisabledItems::contains).toList();
            if (!gone.isEmpty()) {
                hidden.addAll(gone);
                runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, gone);
            }
        }
    }
}
