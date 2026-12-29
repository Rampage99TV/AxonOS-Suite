package it.axonos.items.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;


@Pseudo
@Mixin(targets = "me.shedaniel.rei.impl.common.entry.type.PreFilteredEntryList$InternalListView", remap = false)
public abstract class ReiEntryListMixin {

    @Redirect(method = "iterator", at = @At(value = "INVOKE", target = "Ljava/util/List;iterator()Ljava/util/Iterator;", ordinal = 1), require = 0)
    private Iterator<?> axonos_items$iterateCopy(List<?> entries) {
        List<?> copy = new ArrayList<>(entries);
        copy.removeIf(Objects::isNull);
        return copy.iterator();
    }
}
