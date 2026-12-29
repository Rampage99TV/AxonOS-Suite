package it.axonos.stages.client.gui;

import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.stages.model.StageDefinition;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;


public final class StageToast implements Toast {

    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("toast/advancement");
    private static final long DISPLAY_MS = 5000L;
    private static final int TEXT_X = 30;

    private final StageDefinition stage;
    private Visibility wanted = Visibility.SHOW;

    public StageToast(StageDefinition stage) {
        this.stage = stage;
    }

    @Override
    public Visibility getWantedVisibility() {
        return wanted;
    }

    @Override
    public void update(ToastManager toasts, long visibleMs) {
        wanted = visibleMs >= DISPLAY_MS * toasts.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long visibleMs) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BACKGROUND, 0, 0, width(), height());
        String title = AxonDrawHelper.ellipsize(font, Component.translatable("axonos_stages.toast.unlocked").getString(), width() - TEXT_X - 6);
        String name = AxonDrawHelper.ellipsize(font, stage.displayName(), width() - TEXT_X - 6);
        AxonDrawHelper.drawFlatText(graphics, font, title, TEXT_X, 7, AxonTheme.STATUS_WARN);
        AxonDrawHelper.drawFlatText(graphics, font, name, TEXT_X, 18, AxonTheme.TEXT_PRIMARY);
        AxonDrawHelper.drawItem(graphics, StageIcons.of(stage), 8, 8);
    }
}
