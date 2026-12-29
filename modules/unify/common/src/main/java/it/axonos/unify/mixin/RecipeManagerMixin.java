package it.axonos.unify.mixin;

import it.axonos.unify.server.RecipeUnifier;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;


@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {

    private static final String AXONOS_PREPARE =
        "prepare(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)Lnet/minecraft/world/item/crafting/RecipeMap;";

    @Shadow
    @Final
    private HolderLookup.Provider registries;

    @Inject(method = AXONOS_PREPARE, at = @At("HEAD"))
    private void axonos_unify$begin(ResourceManager manager, ProfilerFiller profiler, CallbackInfoReturnable<RecipeMap> cir) {
        RecipeUnifier.begin(registries);
    }

    @Inject(method = AXONOS_PREPARE, at = @At("RETURN"), cancellable = true)
    private void axonos_unify$removeDuplicates(ResourceManager manager, ProfilerFiller profiler, CallbackInfoReturnable<RecipeMap> cir) {
        RecipeUnifier.end();
        RecipeMap loaded = cir.getReturnValue();
        Set<Identifier> redundant = RecipeUnifier.redundant(loaded.values(), registries);
        if (!redundant.isEmpty()) {
            cir.setReturnValue(RecipeMap.create(loaded.values().stream().filter(holder -> !redundant.contains(holder.id().identifier())).toList()));
        }
    }
}
