package it.axonos.keybinds.mixin;

import it.axonos.keybinds.client.AxonKeybindsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

 
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen axonos_keybinds$replaceKeyBindsScreen(Screen next) {
        return AxonKeybindsClient.redirectScreen(next, ((Minecraft) (Object) this).screen);
    }
}
