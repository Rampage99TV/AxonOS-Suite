package it.axonos.items.mixin;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;


@Mixin(CreativeModeTabs.class)
public interface CreativeModeTabsAccessor {

    @Nullable
    @Accessor("CACHED_PARAMETERS")
    static CreativeModeTab.ItemDisplayParameters axonos_items$getCachedParameters() {
        throw new AssertionError();
    }

    @Accessor("CACHED_PARAMETERS")
    static void axonos_items$setCachedParameters(CreativeModeTab.ItemDisplayParameters parameters) {
        throw new AssertionError();
    }
}
