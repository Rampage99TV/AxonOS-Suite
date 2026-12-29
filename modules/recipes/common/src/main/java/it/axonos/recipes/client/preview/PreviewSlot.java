package it.axonos.recipes.client.preview;

import net.minecraft.world.item.ItemStack;

import java.util.List;

 
public record PreviewSlot(boolean output, List<ItemStack> items, List<String> fluids, List<String> others,
                          int x, int y, int w, int h) {

    public boolean contains(double px, double py) {
        return px >= x && py >= y && px < x + w && py < y + h;
    }

     
    public boolean fluid() {
        return items.isEmpty() && !fluids.isEmpty();
    }

    public boolean isEmpty() {
        return items.isEmpty() && fluids.isEmpty() && others.isEmpty();
    }
}
