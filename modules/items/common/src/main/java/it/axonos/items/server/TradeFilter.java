package it.axonos.items.server;

import it.axonos.items.DisabledItems;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.jetbrains.annotations.Nullable;


public final class TradeFilter {

    private TradeFilter() {
    }

    public static boolean isDisabled(MerchantOffer offer) {
        return DisabledItems.contains(offer.getResult()) || DisabledItems.contains(offer.getBaseCostA()) || DisabledItems.contains(offer.getCostB());
    }

    public static MerchantOffers allowed(MerchantOffers all) {
        MerchantOffers result = new MerchantOffers();
        for (MerchantOffer offer : all) {
            if (!isDisabled(offer)) {
                result.add(offer);
            }
        }
        return result;
    }

    public static MerchantOffers merge(MerchantOffers all, @Nullable MerchantOffers shown) {
        if (shown != null) {
            for (MerchantOffer offer : shown) {
                if (all.stream().noneMatch(known -> known == offer)) {
                    all.add(offer);
                }
            }
        }
        return all;
    }
}
