package it.axonos.unify.client.viewer;

import it.axonos.unify.AxonUnifyCommon;
import it.axonos.unify.client.ClientUnify;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;


@JeiPlugin
public final class UnifyJeiPlugin implements IModPlugin {

    private final List<ItemStack> removed = new ArrayList<>();

    @Override
    public ResourceLocation getPluginUid() {
        return AxonUnifyCommon.id("hidden_items");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        removed.clear();
        ClientUnify.setViewer(() -> refresh(runtime.getIngredientManager()));
        refresh(runtime.getIngredientManager());
    }

    @Override
    public void onRuntimeUnavailable() {
        removed.clear();
        ClientUnify.setViewer(() -> { });
    }

    private void refresh(IIngredientManager ingredients) {
        Set<Item> hidden = ClientUnify.hidden();
        List<ItemStack> back = removed.stream().filter(stack -> !hidden.contains(stack.getItem())).toList();
        if (!back.isEmpty()) {
            ingredients.addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, back);
            removed.removeAll(back);
        }
        List<ItemStack> gone = ingredients.getAllIngredients(VanillaTypes.ITEM_STACK).stream()
            .filter(stack -> hidden.contains(stack.getItem())).toList();
        if (!gone.isEmpty()) {
            ingredients.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, gone);
            removed.addAll(gone);
        }
    }
}
