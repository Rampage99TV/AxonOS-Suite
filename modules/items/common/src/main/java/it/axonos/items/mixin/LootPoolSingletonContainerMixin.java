package it.axonos.items.mixin;

import it.axonos.items.DisabledItems;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntry;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;


@Mixin(LootPoolSingletonContainer.class)
public abstract class LootPoolSingletonContainerMixin {

    @Inject(method = "expand", at = @At("HEAD"), cancellable = true)
    private void axonos_items$skipDisabled(LootContext context, Consumer<LootPoolEntry> entries, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof LootItemAccessor entry && DisabledItems.contains(entry.axonos_items$getItem().value())) {
            cir.setReturnValue(false);
        }
    }
}
