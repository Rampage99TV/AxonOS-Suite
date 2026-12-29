package it.axonos.unify.client.viewer;

import it.axonos.unify.client.ClientUnify;
import me.shedaniel.rei.api.client.entry.filtering.base.BasicFilteringRule;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.common.entry.EntryStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;


public class UnifyReiPlugin implements REIClientPlugin {

    @Override
    public void registerBasicEntryFiltering(BasicFilteringRule<?> rule) {
        BasicFilteringRule.MarkDirty hidden = rule.hide(UnifyReiPlugin::hiddenEntries);
        ClientUnify.setViewer(hidden::markDirty);
    }

    private static Collection<EntryStack<?>> hiddenEntries() {
        Set<Item> hidden = ClientUnify.hidden();
        return EntryRegistry.getInstance().getEntryStacks()
            .filter(entry -> entry.getValue() instanceof ItemStack stack && hidden.contains(stack.getItem())).collect(Collectors.toList());
    }
}
