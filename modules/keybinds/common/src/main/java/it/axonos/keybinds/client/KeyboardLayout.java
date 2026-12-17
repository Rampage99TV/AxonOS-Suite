package it.axonos.keybinds.client;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.sdl.SDLScancode;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;


public final class KeyboardLayout {


    public record KeyCap(int code, String label, float x, float y, float w, float h) {

        public KeyCap(int code, String label, float x, float y, float w) {
            this(code, label, x, y, w, 1);
        }

        public InputConstants.Key key() {
            return InputConstants.Type.KEYBOARD.getOrCreate(code);
        }
    }

    public enum Size {
        FULL("100%", 22.75F, 6.25F),
        TKL("TKL", 18.5F, 6.25F),
        COMPACT("75%", 16F, 6.25F),
        SIXTY("60%", 15F, 5F);

        private final String label;
        private final float widthUnits;
        private final float heightUnits;

        Size(String label, float widthUnits, float heightUnits) {
            this.label = label;
            this.widthUnits = widthUnits;
            this.heightUnits = heightUnits;
        }

        public String label() {
            return label;
        }

        public float widthUnits() {
            return widthUnits;
        }

        public float heightUnits() {
            return heightUnits;
        }
    }

    public enum Language {
        US("US", "English (US)", false),
        UK("UK", "English (UK)", true),
        IT("IT", "Italiano", true),
        DE("DE", "Deutsch", true),
        FR("FR", "Français", true),
        ES("ES", "Español", true);

        private final String code;
        private final String label;
        private final boolean iso;

        Language(String code, String label, boolean iso) {
            this.code = code;
            this.label = label;
            this.iso = iso;
        }

        public String code() {
            return code;
        }

        public String label() {
            return label;
        }

        public boolean iso() {
            return iso;
        }

        public static Language forMinecraftLanguage(String languageCode) {
            String code = languageCode == null ? "" : languageCode.toLowerCase(Locale.ROOT);
            if (code.equals("en_gb")) {
                return UK;
            }
            if (code.startsWith("it_")) {
                return IT;
            }
            if (code.startsWith("de_")) {
                return DE;
            }
            if (code.startsWith("fr_")) {
                return FR;
            }
            if (code.startsWith("es_")) {
                return ES;
            }
            return US;
        }
    }

    private static final Map<Size, Map<Language, List<KeyCap>>> CACHE = new EnumMap<>(Size.class);

    private static final Map<String, String> SHORT_LABELS = Map.of(
        "Backspace", "Bksp",
        "Enter", "Ent",
        "Insert", "Ins",
        "Print", "Prt",
        "Scroll", "Scr",
        "Pause", "Pau",
        "Shift", "Shft");

    private KeyboardLayout() {
    }

    public static String shortLabel(String label) {
        return SHORT_LABELS.getOrDefault(label, label);
    }

    public static synchronized List<KeyCap> keys(Size size, Language language) {
        return CACHE.computeIfAbsent(size, s -> new EnumMap<>(Language.class))
            .computeIfAbsent(language, l -> build(size, l));
    }

    private static List<KeyCap> build(Size size, Language language) {
        Map<Integer, String> labels = labels(language);
        List<KeyCap> keys = new ArrayList<>();
        float top = size == Size.SIXTY ? 0 : 1.25F;
        if (size == Size.FULL || size == Size.TKL) {
            functionRow(keys, 1, 0.5F);
            float nav = 15.5F;
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_PRINTSCREEN, "Print", nav, 0, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_SCROLLLOCK, "Scroll", nav + 1, 0, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_PAUSE, "Pause", nav + 2, 0, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_INSERT, "Insert", nav, top, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_HOME, "Home", nav + 1, top, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_PAGEUP, "PgUp", nav + 2, top, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_DELETE, "Del", nav, top + 1, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_END, "End", nav + 1, top + 1, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_PAGEDOWN, "PgDn", nav + 2, top + 1, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_UP, "↑", nav + 1, top + 3, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_LEFT, "←", nav, top + 4, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_DOWN, "↓", nav + 1, top + 4, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_RIGHT, "→", nav + 2, top + 4, 1));
            mainBlock(keys, labels, language.iso(), top, 2.75F);
            fullBottomRow(keys, top + 4);
            if (size == Size.FULL) {
                numpad(keys, 18.75F, top);
            }
        } else if (size == Size.COMPACT) {
            functionRow(keys, 1.25F, 0.25F);
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_PRINTSCREEN, "Print", 14, 0, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_DELETE, "Del", 15, 0, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_HOME, "Home", 15, top, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_PAGEUP, "PgUp", 15, top + 1, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_PAGEDOWN, "PgDn", 15, top + 2, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_UP, "↑", 14, top + 3, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_END, "End", 15, top + 3, 1));
            mainBlock(keys, labels, language.iso(), top, 1.75F);
            float[] widths = {1.25F, 1.25F, 1.25F, 6.25F, 1, 1};
            int[] codes = {SDLScancode.SDL_SCANCODE_LCTRL, SDLScancode.SDL_SCANCODE_LGUI, SDLScancode.SDL_SCANCODE_LALT, SDLScancode.SDL_SCANCODE_SPACE, SDLScancode.SDL_SCANCODE_RALT, SDLScancode.SDL_SCANCODE_RCTRL};
            String[] names = {"Ctrl", "Win", "Alt", "Space", "Alt", "Ctrl"};
            row(keys, top + 4, widths, codes, names);
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_LEFT, "←", 13, top + 4, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_DOWN, "↓", 14, top + 4, 1));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_RIGHT, "→", 15, top + 4, 1));
        } else {
            mainBlock(keys, labels, language.iso(), top, 2.75F);
            fullBottomRow(keys, top + 4);
        }
        return List.copyOf(keys);
    }

    private static void functionRow(List<KeyCap> keys, float start, float groupGap) {
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_ESCAPE, "Esc", 0, 0, 1));
        for (int n = 0; n < 12; n++) {
            float x = start + n + (n / 4) * groupGap;
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_F1 + n, "F" + (n + 1), x, 0, 1));
        }
    }

    private static void mainBlock(List<KeyCap> keys, Map<Integer, String> labels, boolean iso, float y, float rightShift) {
        float x = keyRow(keys, labels, y, 0, new int[]{SDLScancode.SDL_SCANCODE_GRAVE, SDLScancode.SDL_SCANCODE_1, SDLScancode.SDL_SCANCODE_2, SDLScancode.SDL_SCANCODE_3, SDLScancode.SDL_SCANCODE_4, SDLScancode.SDL_SCANCODE_5, SDLScancode.SDL_SCANCODE_6, SDLScancode.SDL_SCANCODE_7,
            SDLScancode.SDL_SCANCODE_8, SDLScancode.SDL_SCANCODE_9, SDLScancode.SDL_SCANCODE_0, SDLScancode.SDL_SCANCODE_MINUS, SDLScancode.SDL_SCANCODE_EQUALS}, "`1234567890-=");
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_BACKSPACE, "Backspace", x, y, 2));

        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_TAB, "Tab", 0, y + 1, 1.5F));
        x = keyRow(keys, labels, y + 1, 1.5F, new int[]{SDLScancode.SDL_SCANCODE_Q, SDLScancode.SDL_SCANCODE_W, SDLScancode.SDL_SCANCODE_E, SDLScancode.SDL_SCANCODE_R, SDLScancode.SDL_SCANCODE_T, SDLScancode.SDL_SCANCODE_Y, SDLScancode.SDL_SCANCODE_U, SDLScancode.SDL_SCANCODE_I, SDLScancode.SDL_SCANCODE_O,
            SDLScancode.SDL_SCANCODE_P, SDLScancode.SDL_SCANCODE_LEFTBRACKET, SDLScancode.SDL_SCANCODE_RIGHTBRACKET}, "QWERTYUIOP[]");
        if (iso) {
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_RETURN, "Enter", 13.75F, y + 1, 1.25F, 2));
        } else {
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_BACKSLASH, label(labels, SDLScancode.SDL_SCANCODE_BACKSLASH, "\\"), x, y + 1, 1.5F));
        }

        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_CAPSLOCK, "Caps", 0, y + 2, 1.75F));
        x = keyRow(keys, labels, y + 2, 1.75F, new int[]{SDLScancode.SDL_SCANCODE_A, SDLScancode.SDL_SCANCODE_S, SDLScancode.SDL_SCANCODE_D, SDLScancode.SDL_SCANCODE_F, SDLScancode.SDL_SCANCODE_G, SDLScancode.SDL_SCANCODE_H, SDLScancode.SDL_SCANCODE_J, SDLScancode.SDL_SCANCODE_K, SDLScancode.SDL_SCANCODE_L,
            SDLScancode.SDL_SCANCODE_SEMICOLON, SDLScancode.SDL_SCANCODE_APOSTROPHE}, "ASDFGHJKL;'");
        if (iso) {
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_BACKSLASH, label(labels, SDLScancode.SDL_SCANCODE_BACKSLASH, "\\"), x, y + 2, 1));
        } else {
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_RETURN, "Enter", x, y + 2, 2.25F));
        }

        if (iso) {
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_LSHIFT, "Shift", 0, y + 3, 1.25F));
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_NONUSBACKSLASH, label(labels, SDLScancode.SDL_SCANCODE_NONUSBACKSLASH, "<"), 1.25F, y + 3, 1));
        } else {
            keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_LSHIFT, "Shift", 0, y + 3, 2.25F));
        }
        x = keyRow(keys, labels, y + 3, 2.25F, new int[]{SDLScancode.SDL_SCANCODE_Z, SDLScancode.SDL_SCANCODE_X, SDLScancode.SDL_SCANCODE_C, SDLScancode.SDL_SCANCODE_V, SDLScancode.SDL_SCANCODE_B, SDLScancode.SDL_SCANCODE_N, SDLScancode.SDL_SCANCODE_M, SDLScancode.SDL_SCANCODE_COMMA,
            SDLScancode.SDL_SCANCODE_PERIOD, SDLScancode.SDL_SCANCODE_SLASH}, "ZXCVBNM,./");
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_RSHIFT, "Shift", x, y + 3, rightShift));
    }

    private static void fullBottomRow(List<KeyCap> keys, float y) {
        float[] widths = {1.25F, 1.25F, 1.25F, 6.25F, 1.25F, 1.25F, 1.25F, 1.25F};
        int[] codes = {SDLScancode.SDL_SCANCODE_LCTRL, SDLScancode.SDL_SCANCODE_LGUI, SDLScancode.SDL_SCANCODE_LALT, SDLScancode.SDL_SCANCODE_SPACE, SDLScancode.SDL_SCANCODE_RALT, SDLScancode.SDL_SCANCODE_RGUI, SDLScancode.SDL_SCANCODE_APPLICATION,
            SDLScancode.SDL_SCANCODE_RCTRL};
        String[] names = {"Ctrl", "Win", "Alt", "Space", "Alt", "Win", "Menu", "Ctrl"};
        row(keys, y, widths, codes, names);
    }

    private static void row(List<KeyCap> keys, float y, float[] widths, int[] codes, String[] names) {
        float x = 0;
        for (int i = 0; i < codes.length; i++) {
            keys.add(new KeyCap(codes[i], names[i], x, y, widths[i]));
            x += widths[i];
        }
    }

    private static void numpad(List<KeyCap> keys, float x, float y) {
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_NUMLOCKCLEAR, "Num", x, y, 1));
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_KP_DIVIDE, "/", x + 1, y, 1));
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_KP_MULTIPLY, "*", x + 2, y, 1));
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_KP_MINUS, "-", x + 3, y, 1));
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_KP_7, "7", x, y + 1, 1));
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_KP_8, "8", x + 1, y + 1, 1));
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_KP_9, "9", x + 2, y + 1, 1));
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_KP_PLUS, "+", x + 3, y + 1, 1, 2));
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_KP_4, "4", x, y + 2, 1));
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_KP_5, "5", x + 1, y + 2, 1));
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_KP_6, "6", x + 2, y + 2, 1));
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_KP_1, "1", x, y + 3, 1));
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_KP_2, "2", x + 1, y + 3, 1));
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_KP_3, "3", x + 2, y + 3, 1));
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_KP_ENTER, "Ent", x + 3, y + 3, 1, 2));
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_KP_0, "0", x, y + 4, 2));
        keys.add(new KeyCap(SDLScancode.SDL_SCANCODE_KP_PERIOD, ".", x + 2, y + 4, 1));
    }

    private static float keyRow(List<KeyCap> keys, Map<Integer, String> labels, float y, float x, int[] codes, String defaults) {
        for (int i = 0; i < codes.length; i++) {
            keys.add(new KeyCap(codes[i], label(labels, codes[i], String.valueOf(defaults.charAt(i))), x + i, y, 1));
        }
        return x + codes.length;
    }

    private static String label(Map<Integer, String> labels, int code, String fallback) {
        return labels.getOrDefault(code, fallback);
    }

    private static Map<Integer, String> labels(Language language) {
        Map<Integer, String> map = new HashMap<>();
        switch (language) {
            case UK -> {
                map.put(SDLScancode.SDL_SCANCODE_BACKSLASH, "#");
                map.put(SDLScancode.SDL_SCANCODE_NONUSBACKSLASH, "\\");
            }
            case IT -> {
                map.put(SDLScancode.SDL_SCANCODE_GRAVE, "\\");
                map.put(SDLScancode.SDL_SCANCODE_MINUS, "'");
                map.put(SDLScancode.SDL_SCANCODE_EQUALS, "ì");
                map.put(SDLScancode.SDL_SCANCODE_LEFTBRACKET, "è");
                map.put(SDLScancode.SDL_SCANCODE_RIGHTBRACKET, "+");
                map.put(SDLScancode.SDL_SCANCODE_SEMICOLON, "ò");
                map.put(SDLScancode.SDL_SCANCODE_APOSTROPHE, "à");
                map.put(SDLScancode.SDL_SCANCODE_BACKSLASH, "ù");
                map.put(SDLScancode.SDL_SCANCODE_SLASH, "-");
            }
            case DE -> {
                map.put(SDLScancode.SDL_SCANCODE_GRAVE, "^");
                map.put(SDLScancode.SDL_SCANCODE_MINUS, "ß");
                map.put(SDLScancode.SDL_SCANCODE_EQUALS, "´");
                map.put(SDLScancode.SDL_SCANCODE_Y, "Z");
                map.put(SDLScancode.SDL_SCANCODE_Z, "Y");
                map.put(SDLScancode.SDL_SCANCODE_LEFTBRACKET, "Ü");
                map.put(SDLScancode.SDL_SCANCODE_RIGHTBRACKET, "+");
                map.put(SDLScancode.SDL_SCANCODE_SEMICOLON, "Ö");
                map.put(SDLScancode.SDL_SCANCODE_APOSTROPHE, "Ä");
                map.put(SDLScancode.SDL_SCANCODE_BACKSLASH, "#");
                map.put(SDLScancode.SDL_SCANCODE_SLASH, "-");
            }
            case FR -> {
                map.put(SDLScancode.SDL_SCANCODE_GRAVE, "²");
                String digits = "&é\"'(-è_çà";
                int[] codes = {SDLScancode.SDL_SCANCODE_1, SDLScancode.SDL_SCANCODE_2, SDLScancode.SDL_SCANCODE_3, SDLScancode.SDL_SCANCODE_4, SDLScancode.SDL_SCANCODE_5, SDLScancode.SDL_SCANCODE_6, SDLScancode.SDL_SCANCODE_7, SDLScancode.SDL_SCANCODE_8, SDLScancode.SDL_SCANCODE_9, SDLScancode.SDL_SCANCODE_0};
                for (int i = 0; i < codes.length; i++) {
                    map.put(codes[i], String.valueOf(digits.charAt(i)));
                }
                map.put(SDLScancode.SDL_SCANCODE_MINUS, ")");
                map.put(SDLScancode.SDL_SCANCODE_Q, "A");
                map.put(SDLScancode.SDL_SCANCODE_W, "Z");
                map.put(SDLScancode.SDL_SCANCODE_A, "Q");
                map.put(SDLScancode.SDL_SCANCODE_Z, "W");
                map.put(SDLScancode.SDL_SCANCODE_LEFTBRACKET, "^");
                map.put(SDLScancode.SDL_SCANCODE_RIGHTBRACKET, "$");
                map.put(SDLScancode.SDL_SCANCODE_SEMICOLON, "M");
                map.put(SDLScancode.SDL_SCANCODE_APOSTROPHE, "ù");
                map.put(SDLScancode.SDL_SCANCODE_BACKSLASH, "*");
                map.put(SDLScancode.SDL_SCANCODE_M, ",");
                map.put(SDLScancode.SDL_SCANCODE_COMMA, ";");
                map.put(SDLScancode.SDL_SCANCODE_PERIOD, ":");
                map.put(SDLScancode.SDL_SCANCODE_SLASH, "!");
            }
            case ES -> {
                map.put(SDLScancode.SDL_SCANCODE_GRAVE, "º");
                map.put(SDLScancode.SDL_SCANCODE_MINUS, "'");
                map.put(SDLScancode.SDL_SCANCODE_EQUALS, "¡");
                map.put(SDLScancode.SDL_SCANCODE_LEFTBRACKET, "`");
                map.put(SDLScancode.SDL_SCANCODE_RIGHTBRACKET, "+");
                map.put(SDLScancode.SDL_SCANCODE_SEMICOLON, "Ñ");
                map.put(SDLScancode.SDL_SCANCODE_APOSTROPHE, "´");
                map.put(SDLScancode.SDL_SCANCODE_BACKSLASH, "Ç");
                map.put(SDLScancode.SDL_SCANCODE_SLASH, "-");
            }
            default -> {
            }
        }
        return map;
    }
}
