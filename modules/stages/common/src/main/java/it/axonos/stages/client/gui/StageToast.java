package it.axonos.stages.client.gui;

import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.stages.model.StageDefinition;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;


public final class StageToast implements Toast {

    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("toast/advancement");
    private static final long DISPLAY_MS = 5000L;
    private static final int TEXT_X = 30;

    private final StageDefinition stage;

    public StageToast(StageDefinition stage) {
        this.stage = stage;
    }

    @Override
    public Visibility render(GuiGraphics graphics, ToastComponent toasts, long visibleMs) {
        graphics.blitSprite(BACKGROUND, 0, 0, width(), height());
        Font font = toasts.getMinecraft().font;
        String title = AxonDrawHelper.ellipsize(font, Component.translatable("axonos_stages.toast.unlocked").getString(), width() - TEXT_X - 6);
        String name = AxonDrawHelper.ellipsize(font, stage.displayName(), width() - TEXT_X - 6);
        AxonDrawHelper.drawFlatText(graphics, font, title, TEXT_X, 7, AxonTheme.STATUS_WARN);
        AxonDrawHelper.drawFlatText(graphics, font, name, TEXT_X, 18, AxonTheme.TEXT_PRIMARY);
        AxonDrawHelper.drawItem(graphics, StageIcons.of(stage), 8, 8);
        return visibleMs >= DISPLAY_MS * toasts.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
    }
}
