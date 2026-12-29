package it.axonos.unify.mixin;

import it.axonos.unify.server.ServerUnify;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;


@Mixin(LootTable.class)
public abstract class LootTableMixin {

    @ModifyVariable(
        method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V",
        at = @At("HEAD"),
        argsOnly = true)
    private Consumer<ItemStack> axonos_unify$unifyDrops(Consumer<ItemStack> output) {
        return stack -> output.accept(ServerUnify.unify(stack));
    }

    @Inject(
        method = "getRandomItems(Lnet/minecraft/world/level/storage/loot/LootContext;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;",
        at = @At("RETURN"))
    private void axonos_unify$unifyAddedDrops(LootContext context, CallbackInfoReturnable<ObjectArrayList<ItemStack>> cir) {
        cir.getReturnValue().replaceAll(ServerUnify::unify);
    }
}
