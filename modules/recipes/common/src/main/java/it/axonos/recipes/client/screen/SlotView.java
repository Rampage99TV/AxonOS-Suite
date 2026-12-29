package it.axonos.recipes.client.screen;

import it.axonos.core.util.AxonRegistryHelper;
import it.axonos.recipes.schema.SlotModel;
import net.minecraft.util.Util;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;

import java.util.List;
import java.util.Optional;

 
public final class SlotView {

    private SlotView() {
    }

    public static boolean isFluid(String value) {
        return value.startsWith(SlotModel.FLUID_PREFIX);
    }

    private static String fluidPart(String value) {
        return value.substring(SlotModel.FLUID_PREFIX.length());
    }

     
    public static List<Fluid> fluids(String value) {
        String fluid = fluidPart(value);
        if (fluid.startsWith(SlotModel.TAG_PREFIX)) {
            Identifier tag = AxonRegistryHelper.parseId(fluid.substring(1));
            return tag == null ? List.of() : AxonRegistryHelper.fluidTagContents(tag);
        }
        return AxonRegistryHelper.fluid(fluid).map(List::of).orElse(List.of());
    }

     
    public static ItemStack displayStack(String value) {
        if (value.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (value.equals(SlotModel.UNKNOWN)) {
            return new ItemStack(Items.STRUCTURE_VOID);
        }
        if (isFluid(value)) {
            List<Fluid> fluids = fluids(value);
            if (fluids.isEmpty()) {
                return new ItemStack(Items.BARRIER);
            }
            ItemStack icon = AxonRegistryHelper.fluidIcon(fluids.get((int) (Util.getMillis() / 1000L % fluids.size())));
            return icon.isEmpty() ? new ItemStack(Items.BUCKET) : icon;
        }
        ItemStack stack = IngredientView.displayStack(value);
        return stack.isEmpty() ? new ItemStack(Items.BARRIER) : stack;
    }

     
    public static boolean isResolvable(String value) {
        if (value.isEmpty() || value.equals(SlotModel.UNKNOWN)) {
            return true;
        }
        return isFluid(value) ? !fluids(value).isEmpty() : IngredientView.isResolvable(value);
    }

     
    public static String displayName(String value) {
        if (value.equals(SlotModel.UNKNOWN)) {
            return "Complex ingredient (edit as JSON)";
        }
        if (isFluid(value)) {
            return fluidPart(value) + " (fluid)";
        }
        return IngredientView.displayName(value);
    }

     
    public static Optional<String> amountLabel(String value, int count) {
        if (count < 0) {
            return Optional.empty();
        }
        if (isFluid(value)) {
            return Optional.of(count % 1000 == 0 ? count / 1000 + "B" : count + "");
        }
        return count > 1 ? Optional.of(String.valueOf(count)) : Optional.empty();
    }
}
