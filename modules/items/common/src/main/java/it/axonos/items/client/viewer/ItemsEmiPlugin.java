package it.axonos.items.client.viewer;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiStack;
import it.axonos.items.DisabledItems;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;

import java.util.List;


@EmiEntrypoint
public final class ItemsEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {
        registry.removeEmiStacks(stack -> DisabledItems.contains(stack.getItemStack()));
        ItemViewers.add("EMI", new EmiViewer());
    }

    private static final class EmiViewer implements ItemViewers.Viewer {

        @Override
        public ItemStack hovered(Screen screen) {
            List<EmiStack> stacks = EmiApi.getHoveredStack(false).getStack().getEmiStacks();
            return stacks.size() == 1 ? stacks.get(0).getItemStack() : ItemStack.EMPTY;
        }

        @Override
        public void refresh() {
        }
    }
}
