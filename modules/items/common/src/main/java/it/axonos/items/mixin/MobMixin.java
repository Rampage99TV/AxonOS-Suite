package it.axonos.items.mixin;

import it.axonos.items.DisabledItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.DropChances;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(Mob.class)
public abstract class MobMixin {

    @Shadow
    public abstract DropChances getDropChances();

    @Inject(method = "dropCustomDeathLoot", at = @At("HEAD"))
    private void axonos_items$loseDisabledGear(ServerLevel level, DamageSource source, boolean byPlayer, CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!getDropChances().isPreserved(slot) && DisabledItems.contains(self.getItemBySlot(slot))) {
                self.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
    }
}
