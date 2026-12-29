package it.axonos.items.mixin;

import it.axonos.items.server.ServerItems;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {

    @Inject(method = "tickServer", at = @At("HEAD"))
    private void axonos_items$tick(CallbackInfo ci) {
        ServerItems.tick((MinecraftServer) (Object) this);
    }
}
