package it.axonos.items.api;

import it.axonos.items.DisabledItems;
import net.minecraft.world.item.Item;


public final class AxonItemsApi {

    private AxonItemsApi() {
    }

    public static boolean isDisabled(Item item) {
        return DisabledItems.contains(item);
    }
}
