package it.axonos.unify.client.gui;

import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonScreen;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.core.client.gui.AxonToggle;
import it.axonos.unify.model.UnifySettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;


final class UnifyOptionsScreen extends AxonScreen {

    private static final int PAD = AxonTheme.GRID * 2;
    private static final int MAX_WIDTH = 320;
    private static final int LINE = 10;
    private static final Component HIDE_HELP = Component.literal("Only the kept item is listed. Applies to every player.");
    private static final Component CONVERT_HELP = Component.literal(
        "Items that players already carry turn into the kept one. This cannot be undone.");

    private final UnifyScreen editor;
    private int panelX;
    private int panelWidth;
    private int hideHelpY;
    private int convertHelpY;

    UnifyOptionsScreen(UnifyScreen editor) {
        super(Component.literal("Unify options"), UnifyScreen.ACCENT, editor);
        this.editor = editor;
    }

    UnifyScreen editor() {
        return editor;
    }

    @Override
    protected void initContent() {
        UnifySettings draft = editor.draft();
        panelWidth = Math.min(MAX_WIDTH, width - 2 * PAD);
        panelX = (width - panelWidth) / 2;
        int y = contentY() + PAD;
        addRenderableWidget(new AxonToggle(panelX, y, panelWidth, Component.literal("Hide the other items in JEI and REI"), draft.hideInViewers, accentColor)
            .onChange((toggle, value) -> editor.draft().hideInViewers = value));
        hideHelpY = y + AxonTheme.CONTROL_HEIGHT + 2;
        y = hideHelpY + font.split(HIDE_HELP, helpWidth()).size() * LINE + PAD;
        addRenderableWidget(new AxonToggle(panelX, y, panelWidth, Component.literal("Convert items in inventories"), draft.convertInventories, accentColor)
            .onChange((toggle, value) -> editor.draft().convertInventories = value));
        convertHelpY = y + AxonTheme.CONTROL_HEIGHT + 2;
    }

    private int helpWidth() {
        return panelWidth - 2 * PAD;
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        drawHelp(graphics, HIDE_HELP, hideHelpY);
        drawHelp(graphics, CONVERT_HELP, convertHelpY);
    }

    private void drawHelp(GuiGraphicsExtractor graphics, Component text, int y) {
        for (FormattedCharSequence line : font.split(text, helpWidth())) {
            AxonDrawHelper.drawText(graphics, font, line, panelX + PAD, y, AxonTheme.TEXT_SECONDARY);
            y += LINE;
        }
    }
}
