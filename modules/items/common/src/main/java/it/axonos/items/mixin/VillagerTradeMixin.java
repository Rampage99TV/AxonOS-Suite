package it.axonos.items.mixin;

import it.axonos.items.server.TradeFilter;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.VillagerTrade;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(VillagerTrade.class)
public abstract class VillagerTradeMixin {

    @Inject(method = "getOffer", at = @At("RETURN"), cancellable = true)
    private void axonos_items$skipDisabled(CallbackInfoReturnable<MerchantOffer> cir) {
        MerchantOffer offer = cir.getReturnValue();
        if (offer != null && TradeFilter.isDisabled(offer)) {
            cir.setReturnValue(null);
        }
    }
}
