package it.axonos.unify.mixin;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.gson.JsonElement;
import it.axonos.unify.server.RecipeUnifier;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.Set;


@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {

    private static final String AXONOS_APPLY =
        "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V";

    @Shadow
    @Final
    private HolderLookup.Provider registries;

    @Shadow
    private Multimap<RecipeType<?>, RecipeHolder<?>> byType;

    @Shadow
    private Map<ResourceLocation, RecipeHolder<?>> byName;

    @ModifyVariable(
        method = AXONOS_APPLY,
        at = @At(value = "INVOKE", target = "Lcom/google/common/collect/ImmutableMultimap;builder()Lcom/google/common/collect/ImmutableMultimap$Builder;",
            remap = false),
        argsOnly = true,
        ordinal = 0)
    private Map<ResourceLocation, JsonElement> axonos_unify$unify(Map<ResourceLocation, JsonElement> recipes, Map<ResourceLocation, JsonElement> same,
                                                                ResourceManager resources, ProfilerFiller profiler) {
        return RecipeUnifier.apply(recipes, resources, registries);
    }

    @Inject(method = AXONOS_APPLY, at = @At("TAIL"))
    private void axonos_unify$removeDuplicates(Map<ResourceLocation, JsonElement> recipes, ResourceManager resources, ProfilerFiller profiler,
                                               CallbackInfo ci) {
        Set<ResourceLocation> redundant = RecipeUnifier.redundant(byName.keySet());
        if (redundant.isEmpty()) {
            return;
        }
        ImmutableMultimap.Builder<RecipeType<?>, RecipeHolder<?>> types = ImmutableMultimap.builder();
        ImmutableMap.Builder<ResourceLocation, RecipeHolder<?>> names = ImmutableMap.builder();
        byType.forEach((type, holder) -> {
            if (!redundant.contains(holder.id())) {
                types.put(type, holder);
            }
        });
        byName.forEach((id, holder) -> {
            if (!redundant.contains(id)) {
                names.put(id, holder);
            }
        });
        byType = types.build();
        byName = names.build();
    }
}
