package it.axonos.items.mixin;

import it.axonos.items.DisabledItems;
import net.minecraft.world.flag.FeatureElement;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;


@Mixin(Item.class)
public abstract class ItemMixin implements FeatureElement {

    @Override
    public boolean isEnabled(FeatureFlagSet features) {
        return !DisabledItems.contains((Item) (Object) this) && requiredFeatures().isSubsetOf(features);
    }
}
