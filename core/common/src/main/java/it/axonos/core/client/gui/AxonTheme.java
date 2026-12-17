package it.axonos.core.client.gui;

 
public final class AxonTheme {

     
     
    public static final int BG_BACKDROP = 0x00000000;
     
    public static final int BG_SURFACE = 0x99000000;
     
    public static final int BG_ELEVATED = 0x66000000;
     
    public static final int BG_HOVER = 0x26FFFFFF;

     
     
    public static final int BORDER_SUBTLE = 0xFF3A3A3A;
     
    public static final int BORDER_FOCUS = 0xFFA0A0A0;

     
     
    public static final int TEXT_PRIMARY = 0xFFFFFFFF;
     
    public static final int TEXT_SECONDARY = 0xFFA0A0A0;
     
    public static final int TEXT_MUTED = 0xFF707070;

     
     
    public static final int STATUS_OK = 0xFF55FF55;
     
    public static final int STATUS_WARN = 0xFFFFAA00;
     
    public static final int STATUS_CONFLICT = 0xFFFF5555;

     
     
    public static final int ACCENT_CORE = 0xFF55BBCC;
     
    public static final int ACCENT_KEYBINDS = 0xFFAA88DD;
     
    public static final int ACCENT_RECIPES = 0xFFE0A050;
     
    public static final int ACCENT_LOOT = 0xFF77BB55;
     
    public static final int ACCENT_HUD = 0xFF6699DD;

     
     
    public static final int GRID = 4;
     
    public static final int HEADER_HEIGHT = 32;
     
    public static final int ACTION_BAR_HEIGHT = 36;
     
    public static final int CONTROL_HEIGHT = 20;
     
    public static final int BADGE_HEIGHT = 12;
     
    public static final int COMPACT_WIDTH = 520;
     
    public static final int CORNER_RADIUS = 0;
     
    public static final int CORNER_RADIUS_LARGE = 0;
     
    public static final int LARGE_PANEL_MIN_SIZE = 48;
     
    public static final int FONT_HEIGHT = 8;

    private AxonTheme() {
    }

     

     
    public static int withAlpha(int color, int alpha) {
        return (alpha & 0xFF) << 24 | (color & 0x00FFFFFF);
    }

     
    public static boolean isCompact(int scaledWidth) {
        return scaledWidth < COMPACT_WIDTH;
    }
}
