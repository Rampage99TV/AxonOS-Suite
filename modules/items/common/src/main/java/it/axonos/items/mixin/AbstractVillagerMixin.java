package it.axonos.items.mixin;

import it.axonos.items.server.TradeFilter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(AbstractVillager.class)
public abstract class AbstractVillagerMixin {

    @Shadow
    @Nullable
    protected MerchantOffers offers;

    @Unique
    @Nullable
    private MerchantOffers axonos_items$allOffers;

    @Shadow
    public abstract MerchantOffers getOffers();

    @Redirect(method = "addOffersFromItemListings", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/npc/VillagerTrades$ItemListing;getOffer(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/util/RandomSource;)Lnet/minecraft/world/item/trading/MerchantOffer;"))
    @Nullable
    private MerchantOffer axonos_items$skipDisabled(VillagerTrades.ItemListing listing, Entity trader, RandomSource random) {
        MerchantOffer offer = listing.getOffer(trader, random);
        return offer != null && TradeFilter.isDisabled(offer) ? null : offer;
    }

    @Inject(method = "setTradingPlayer", at = @At("HEAD"))
    private void axonos_items$hideDisabled(@Nullable Player player, CallbackInfo ci) {
        axonos_items$restore();
        if (player == null || player.level().isClientSide) {
            return;
        }
        MerchantOffers all = getOffers();
        MerchantOffers shown = TradeFilter.allowed(all);
        if (shown.size() != all.size()) {
            this.axonos_items$allOffers = all;
            this.offers = shown;
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("HEAD"))
    private void axonos_items$saveAll(CompoundTag tag, CallbackInfo ci) {
        if (this.axonos_items$allOffers != null) {
            MerchantOffers shown = this.offers;
            axonos_items$restore();
            this.axonos_items$allOffers = shown;
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void axonos_items$hideAgain(CompoundTag tag, CallbackInfo ci) {
        if (this.axonos_items$allOffers != null) {
            MerchantOffers all = this.offers;
            this.offers = this.axonos_items$allOffers;
            this.axonos_items$allOffers = all;
        }
    }

    @Unique
    private void axonos_items$restore() {
        if (this.axonos_items$allOffers != null) {
            this.offers = TradeFilter.merge(this.axonos_items$allOffers, this.offers);
            this.axonos_items$allOffers = null;
        }
    }
}
