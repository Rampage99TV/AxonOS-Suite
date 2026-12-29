package it.axonos.core.client.gui;

import it.axonos.core.internal.client.HistoryScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

 
public abstract class AxonScreen extends Screen {

     
    public static final int MARGIN = 8;
     
    public static final int ACTION_GAP = 8;
     
    public static final int ACCENT_SQUARE = 8;
     
    private static final int GRID_GAP = 4;

    protected final int accentColor;
    @Nullable
    protected final Screen parent;
    @Nullable
    private String versionTag;
    @Nullable
    private Component statusHint;

    protected AxonButton closeButton;
    @Nullable
    private AxonButton historyButton;
    private final List<AxonButton> leftActions = new ArrayList<>();
    private final List<AxonButton> rightActions = new ArrayList<>();
    private int headerCenterLeft;
    private int hintLeft;
    private int hintRight;

     
    protected AxonScreen(Component title, int accentColor, @Nullable Screen parent) {
        super(title);
        this.accentColor = accentColor;
        this.parent = parent;
    }

    protected AxonScreen(Component title, int accentColor) {
        this(title, accentColor, null);
    }

     

    public int getAccentColor() {
        return accentColor;
    }

     
    public void setVersionTag(@Nullable String versionTag) {
        this.versionTag = versionTag;
    }

     
    public void setStatusHint(@Nullable Component statusHint) {
        this.statusHint = statusHint;
    }

     
    public boolean isCompactMode() {
        return AxonTheme.isCompact(width);
    }

     

     
    public int headerCenterLeft() {
        return headerCenterLeft;
    }

     
    public int headerCenterRight() {
        AxonButton first = historyButton != null ? historyButton : closeButton;
        return first != null ? first.getX() - MARGIN : width - MARGIN;
    }

     
    public int headerControlY() {
        return (AxonTheme.HEADER_HEIGHT - AxonTheme.CONTROL_HEIGHT) / 2;
    }

    public int contentX() {
        return 0;
    }

    public int contentY() {
        return AxonTheme.HEADER_HEIGHT;
    }

    public int contentWidth() {
        return width;
    }

    public int contentHeight() {
        return Math.max(0, height - AxonTheme.HEADER_HEIGHT - AxonTheme.ACTION_BAR_HEIGHT);
    }

     
    public int actionBarY() {
        return height - AxonTheme.ACTION_BAR_HEIGHT;
    }

     
    protected void enableContentScissor(GuiGraphicsExtractor graphics) {
        AxonDrawHelper.enableScissor(graphics, contentX(), contentY(), contentWidth(), contentHeight());
    }

     
    protected String historyModule() {
        return "";
    }


    public void onHistoryChanged() {
    }


    protected <T extends AxonButton> T addActionLeft(T button) {
        leftActions.add(button);
        return addRenderableWidget(button);
    }

     
    protected <T extends AxonButton> T addActionRight(T button) {
        rightActions.add(button);
        return addRenderableWidget(button);
    }

     

    @Override
    protected void init() {
        leftActions.clear();
        rightActions.clear();

        Component closeLabel = isCompactMode() ? Component.literal("X") : Component.literal("Close");
        closeButton = AxonButton.secondary(closeLabel, b -> onClose());
        closeButton.setPosition(width - MARGIN - closeButton.getWidth(), headerControlY());
        addRenderableWidget(closeButton);
        historyButton = historyModule().isEmpty() ? null : addRenderableWidget(HistoryScreen.button(this, historyModule(),
            closeButton.getX() - GRID_GAP - AxonTheme.CONTROL_HEIGHT, headerControlY()));

        int titleRight = MARGIN + font.width(title);
        if (versionTag != null && !isCompactMode()) {
            titleRight += GRID_GAP + font.width(versionTag);
        }
        headerCenterLeft = Math.min(titleRight + 2 * MARGIN, headerCenterRight());

        initContent();
        layoutActionBar();
    }

     
    protected abstract void initContent();

    private void layoutActionBar() {
        int y = actionBarY() + (AxonTheme.ACTION_BAR_HEIGHT - AxonTheme.CONTROL_HEIGHT) / 2;

        int x = MARGIN;
        for (AxonButton button : leftActions) {
            button.setPosition(x, y);
            x += button.getWidth() + ACTION_GAP;
        }
        hintLeft = x + (leftActions.isEmpty() ? 0 : ACTION_GAP);

        int rightWidth = 0;
        for (AxonButton button : rightActions) {
            rightWidth += button.getWidth();
        }
        rightWidth += ACTION_GAP * Math.max(0, rightActions.size() - 1);
        int rx = width - MARGIN - rightWidth;
        hintRight = rx - 2 * ACTION_GAP;
        for (AxonButton button : rightActions) {
            button.setPosition(rx, y);
            rx += button.getWidth() + ACTION_GAP;
        }
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.gui.setScreen(parent);
        }
    }

     

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
         
         
        super.extractBackground(graphics);
        AxonDrawHelper.drawListBackground(graphics, 0, contentY(), width, contentHeight());

        renderHeader(graphics, mouseX, mouseY);
        renderActionBar(graphics, mouseX, mouseY);
        renderContent(graphics, mouseX, mouseY, partialTick);
    }

    private void renderHeader(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int h = AxonTheme.HEADER_HEIGHT;
        AxonDrawHelper.drawHeaderSeparator(graphics, 0, h - 2, width);

        int textX = MARGIN;
        int textY = (h - AxonTheme.FONT_HEIGHT) / 2;
        int maxTitle = headerCenterRight() - textX;
        AxonDrawHelper.drawFittedText(graphics, font, title.getString(), textX, textY, maxTitle, AxonTheme.TEXT_PRIMARY, mouseX, mouseY);
        int x = textX + Math.min(maxTitle, font.width(title));

        if (versionTag != null && !isCompactMode()) {
            int tagX = x + GRID_GAP;
            if (tagX + font.width(versionTag) <= headerCenterRight()) {
                AxonDrawHelper.drawText(graphics, font, versionTag, tagX, textY, AxonTheme.TEXT_MUTED);
            }
        }
    }

    private void renderActionBar(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int y = actionBarY();
        AxonDrawHelper.drawFooterSeparator(graphics, 0, y, width);

        if (statusHint != null && hintRight - hintLeft >= 4 * AxonTheme.GRID) {
             
            int textY = y + (AxonTheme.ACTION_BAR_HEIGHT - AxonTheme.FONT_HEIGHT) / 2;
            AxonDrawHelper.drawFittedText(graphics, font, statusHint.getString(), hintLeft, textY, hintRight - hintLeft,
                AxonTheme.TEXT_MUTED, mouseX, mouseY);
        }
    }

     
    protected void renderContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    }
}
