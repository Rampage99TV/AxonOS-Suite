package it.axonos.items.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import it.axonos.items.client.AxonItemsClient;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void axonos_items$disableClicked(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
        if (button.button() == InputConstants.MOUSE_BUTTON_LEFT && action == InputConstants.PRESS && AxonItemsClient.onClick()) {
            ci.cancel();
        }
    }
}
