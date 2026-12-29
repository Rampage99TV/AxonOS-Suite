package it.axonos.items.neoforge.mixin;

import it.axonos.items.DisabledItems;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.CommonHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(value = CommonHooks.class, remap = false)
public abstract class CommonHooksMixin {

    @Inject(method = "modifyLoot(Lnet/minecraft/resources/ResourceLocation;Lit/unimi/dsi/fastutil/objects/ObjectArrayList;Lnet/minecraft/world/level/storage/loot/LootContext;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;",
        at = @At("RETURN"), cancellable = true)
    private static void axonos_items$removeDisabled(CallbackInfoReturnable<ObjectArrayList<ItemStack>> cir) {
        ObjectArrayList<ItemStack> loot = cir.getReturnValue();
        if (loot.stream().anyMatch(DisabledItems::contains)) {
            cir.setReturnValue(new ObjectArrayList<>(loot.stream().filter(stack -> !DisabledItems.contains(stack)).toList()));
        }
    }
}
