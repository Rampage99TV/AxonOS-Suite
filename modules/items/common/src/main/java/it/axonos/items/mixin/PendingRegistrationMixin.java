package it.axonos.items.mixin;

import com.google.gson.JsonElement;
import com.mojang.serialization.Decoder;
import it.axonos.items.server.RecipeFilter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;


@Mixin(targets = "net.minecraft.resources.RegistryLoadTask$PendingRegistration")
public abstract class PendingRegistrationMixin {

    @ModifyVariable(method = "loadFromResource", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static <T> Decoder<T> axonos_items$dropExtraOutputs(Decoder<T> decoder, Decoder<T> same, RegistryOps<JsonElement> ops,
                                                                ResourceKey<T> key, Resource resource) {
        return key.isFor(Registries.RECIPE) ? RecipeFilter.withoutExtraOutputs(decoder) : decoder;
    }
}
