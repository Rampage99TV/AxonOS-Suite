package it.axonos.recipes.client.screen;

import it.axonos.core.util.AxonRegistryHelper;
import it.axonos.recipes.data.CustomRecipeEntry;
import net.minecraft.util.Util;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

 
public final class IngredientView {

    private IngredientView() {
    }

     
    public static List<Item> items(String ingredient) {
        if (ingredient.isEmpty()) {
            return List.of();
        }
        if (CustomRecipeEntry.isTag(ingredient)) {
            Identifier tag = CustomRecipeEntry.tagId(ingredient);
            return tag == null ? List.of() : AxonRegistryHelper.tagItems(AxonRegistryHelper.itemTag(tag));
        }
        return AxonRegistryHelper.item(ingredient).map(List::of).orElse(List.of());
    }

     
    public static ItemStack displayStack(String ingredient) {
        List<Item> items = items(ingredient);
        if (items.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int index = (int) (Util.getMillis() / 1000L % items.size());
        return new ItemStack(items.get(index));
    }

     
    public static boolean isResolvable(String ingredient) {
        return ingredient.isEmpty() || !items(ingredient).isEmpty();
    }

     
    public static String displayName(String ingredient) {
        if (CustomRecipeEntry.isTag(ingredient)) {
            return ingredient;
        }
        return itemName(ingredient).orElse(ingredient);
    }

    public static Optional<String> itemName(String itemId) {
        return AxonRegistryHelper.item(itemId).map(item -> new ItemStack(item).getHoverName().getString());
    }

     
    public static List<String> validate(CustomRecipeEntry entry) {
        List<String> errors = new ArrayList<>(entry.validate());
        if (!entry.getResult().isEmpty() && AxonRegistryHelper.item(entry.getResult()).isEmpty()) {
            errors.add("Unknown output item " + entry.getResult());
        }
        for (String ingredient : entry.getIngredients()) {
            if (!isResolvable(ingredient)) {
                errors.add(CustomRecipeEntry.isTag(ingredient) ? "Tag " + ingredient + " has no items" : "Unknown item " + ingredient);
            }
        }
        return errors;
    }
}
