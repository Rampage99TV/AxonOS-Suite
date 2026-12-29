package it.axonos.unify.client.gui;

import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonScreen;
import it.axonos.core.client.gui.AxonScrollList;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.unify.client.ClientUnify;
import it.axonos.unify.model.MaterialGroups;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;


final class PreferModScreen extends AxonScreen {

    private static final int ROW = 20;
    private static final int PAD = AxonTheme.GRID * 2;
    private static final int MAX_WIDTH = 320;

    private final UnifyScreen editor;

    private record ModRow(String id, String name, int materials) {
    }

    PreferModScreen(UnifyScreen editor) {
        super(Component.literal("Prefer a mod"), UnifyScreen.ACCENT, editor);
        this.editor = editor;
    }

    UnifyScreen editor() {
        return editor;
    }

    @Override
    protected void initContent() {
        List<ModRow> rows = MaterialGroups.countByMod(ClientUnify.groups()).entrySet().stream()
            .map((Map.Entry<String, Integer> entry) -> new ModRow(entry.getKey(), UnifyScreen.modName(entry.getKey()), entry.getValue()))
            .sorted(Comparator.comparingInt((ModRow row) -> -row.materials()).thenComparing(ModRow::name)).toList();
        int panelWidth = Math.min(MAX_WIDTH, width - 2 * PAD);
        int top = contentY() + PAD + 2 * 10 + PAD;
        AxonScrollList<ModRow> list = new AxonScrollList<>((width - panelWidth) / 2, top, panelWidth,
            contentY() + contentHeight() - PAD - top, ROW, accentColor, this::renderRow);
        list.setItems(rows);
        list.onSelect(row -> {
            editor.preferMod(row.id());
            onClose();
        });
        addRenderableWidget(list);
    }

    private void renderRow(GuiGraphicsExtractor graphics, ModRow row, int x, int y, int rowWidth, int rowHeight, boolean hovered, boolean selected) {
        String count = row.materials() == 1 ? "1 material" : row.materials() + " materials";
        int textY = y + (rowHeight - AxonTheme.FONT_HEIGHT) / 2;
        int countX = x + rowWidth - AxonTheme.GRID - font.width(count);
        AxonDrawHelper.drawText(graphics, font, AxonDrawHelper.ellipsize(font, row.name(), countX - x - 2 * PAD), x + AxonTheme.GRID, textY,
            AxonTheme.TEXT_PRIMARY);
        AxonDrawHelper.drawText(graphics, font, count, countX, textY, AxonTheme.TEXT_SECONDARY);
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        AxonDrawHelper.drawCenteredText(graphics, font, "Keep this mod's items wherever it has one.", width / 2, contentY() + PAD, AxonTheme.TEXT_PRIMARY);
        AxonDrawHelper.drawCenteredText(graphics, font, "This replaces choices you already made.", width / 2, contentY() + PAD + 11, AxonTheme.TEXT_SECONDARY);
    }
}
