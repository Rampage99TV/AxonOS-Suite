package it.axonos.stages.neoforge.mixin;

import it.axonos.stages.server.RecipeGuard;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.handling.MainThreadPayloadHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.concurrent.CompletableFuture;


@Mixin(value = MainThreadPayloadHandler.class, remap = false)
public abstract class PayloadHandlerMixin {

    @Redirect(method = "handle", at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/network/handling/IPayloadContext;enqueueWork(Ljava/lang/Runnable;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<Void> axonos_stages$guard(IPayloadContext context, Runnable work, CustomPacketPayload payload,
                                                        IPayloadContext ignored) {
        if (!(context.listener() instanceof ServerGamePacketListenerImpl connection)) {
            return context.enqueueWork(work);
        }
        return context.enqueueWork(() -> {
            RecipeGuard.enter(connection.player);
            try {
                work.run();
            } finally {
                RecipeGuard.exit();
            }
        });
    }
}
