package it.axonos.stages.mixin;

import it.axonos.stages.StageOwned;
import it.axonos.stages.model.StageDefinition;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;


@Mixin(BlockEntity.class)
public abstract class BlockEntityMixin implements StageOwned {

    @Unique
    private static final String AXONOS_STAGES$OWNER = "axonos_stages_owner";

    @Unique
    @Nullable
    private UUID axonos_stages$owner;

    @Unique
    @Nullable
    private StageDefinition axonos_stages$blocked;

    @Unique
    private String axonos_stages$blockedInput = "";

    @Override
    @Nullable
    public UUID axonos_stages$getOwner() {
        return this.axonos_stages$owner;
    }

    @Override
    public void axonos_stages$setOwner(UUID owner) {
        this.axonos_stages$owner = owner;
        BlockEntity self = (BlockEntity) (Object) this;
        if (self.getLevel() != null) {
            self.getLevel().blockEntityChanged(self.getBlockPos());
        }
    }

    @Override
    public void axonos_stages$setBlocked(StageDefinition stage, ItemStack input) {
        this.axonos_stages$blocked = stage;
        this.axonos_stages$blockedInput = BuiltInRegistries.ITEM.getKey(input.getItem()).toString();
    }

    @Override
    @Nullable
    public StageDefinition axonos_stages$getBlocked() {
        Level level = ((BlockEntity) (Object) this).getLevel();
        if (this.axonos_stages$blocked == null || level == null) {
            return null;
        }
        String content = ((BlockEntity) (Object) this).saveCustomOnly(level.registryAccess()).toString();
        return content.contains('"' + this.axonos_stages$blockedInput + '"') ? this.axonos_stages$blocked : null;
    }

    @Inject(method = "saveWithoutMetadata", at = @At("RETURN"))
    private void axonos_stages$save(HolderLookup.Provider registries, CallbackInfoReturnable<CompoundTag> cir) {
        if (this.axonos_stages$owner != null) {
            cir.getReturnValue().putUUID(AXONOS_STAGES$OWNER, this.axonos_stages$owner);
        }
    }

    @Inject(method = "loadWithComponents", at = @At("TAIL"))
    private void axonos_stages$load(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (tag.hasUUID(AXONOS_STAGES$OWNER)) {
            this.axonos_stages$owner = tag.getUUID(AXONOS_STAGES$OWNER);
        }
    }
}
