package it.axonos.check.client;

import it.axonos.core.util.AxonRegistryHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;


public final class ItemIcons {

    private ItemIcons() {
    }

    public static Item item(String id) {
        return AxonRegistryHelper.item(id).orElse(Items.AIR);
    }

    public static ItemStack icon(String id) {
        Item item = item(id);
        return new ItemStack(item == Items.AIR ? Items.BARRIER : item);
    }

    public static String name(String id) {
        Item item = item(id);
        return item == Items.AIR ? id : new ItemStack(item).getHoverName().getString();
    }
}
