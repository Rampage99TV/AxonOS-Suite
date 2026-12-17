package it.axonos.keybinds.client;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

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
            return InputConstants.Type.KEYSYM.getOrCreate(code);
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
            keys.add(new KeyCap(GLFW.GLFW_KEY_PRINT_SCREEN, "Print", nav, 0, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_SCROLL_LOCK, "Scroll", nav + 1, 0, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_PAUSE, "Pause", nav + 2, 0, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_INSERT, "Insert", nav, top, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_HOME, "Home", nav + 1, top, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_PAGE_UP, "PgUp", nav + 2, top, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_DELETE, "Del", nav, top + 1, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_END, "End", nav + 1, top + 1, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_PAGE_DOWN, "PgDn", nav + 2, top + 1, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_UP, "↑", nav + 1, top + 3, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_LEFT, "←", nav, top + 4, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_DOWN, "↓", nav + 1, top + 4, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_RIGHT, "→", nav + 2, top + 4, 1));
            mainBlock(keys, labels, language.iso(), top, 2.75F);
            fullBottomRow(keys, top + 4);
            if (size == Size.FULL) {
                numpad(keys, 18.75F, top);
            }
        } else if (size == Size.COMPACT) {
            functionRow(keys, 1.25F, 0.25F);
            keys.add(new KeyCap(GLFW.GLFW_KEY_PRINT_SCREEN, "Print", 14, 0, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_DELETE, "Del", 15, 0, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_HOME, "Home", 15, top, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_PAGE_UP, "PgUp", 15, top + 1, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_PAGE_DOWN, "PgDn", 15, top + 2, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_UP, "↑", 14, top + 3, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_END, "End", 15, top + 3, 1));
            mainBlock(keys, labels, language.iso(), top, 1.75F);
            float[] widths = {1.25F, 1.25F, 1.25F, 6.25F, 1, 1};
            int[] codes = {GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_LEFT_SUPER, GLFW.GLFW_KEY_LEFT_ALT, GLFW.GLFW_KEY_SPACE, GLFW.GLFW_KEY_RIGHT_ALT, GLFW.GLFW_KEY_RIGHT_CONTROL};
            String[] names = {"Ctrl", "Win", "Alt", "Space", "Alt", "Ctrl"};
            row(keys, top + 4, widths, codes, names);
            keys.add(new KeyCap(GLFW.GLFW_KEY_LEFT, "←", 13, top + 4, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_DOWN, "↓", 14, top + 4, 1));
            keys.add(new KeyCap(GLFW.GLFW_KEY_RIGHT, "→", 15, top + 4, 1));
        } else {
            mainBlock(keys, labels, language.iso(), top, 2.75F);
            fullBottomRow(keys, top + 4);
        }
        return List.copyOf(keys);
    }

    private static void functionRow(List<KeyCap> keys, float start, float groupGap) {
        keys.add(new KeyCap(GLFW.GLFW_KEY_ESCAPE, "Esc", 0, 0, 1));
        for (int n = 0; n < 12; n++) {
            float x = start + n + (n / 4) * groupGap;
            keys.add(new KeyCap(GLFW.GLFW_KEY_F1 + n, "F" + (n + 1), x, 0, 1));
        }
    }

    private static void mainBlock(List<KeyCap> keys, Map<Integer, String> labels, boolean iso, float y, float rightShift) {
        float x = keyRow(keys, labels, y, 0, new int[]{GLFW.GLFW_KEY_GRAVE_ACCENT, GLFW.GLFW_KEY_1, GLFW.GLFW_KEY_2, GLFW.GLFW_KEY_3, GLFW.GLFW_KEY_4, GLFW.GLFW_KEY_5, GLFW.GLFW_KEY_6, GLFW.GLFW_KEY_7,
            GLFW.GLFW_KEY_8, GLFW.GLFW_KEY_9, GLFW.GLFW_KEY_0, GLFW.GLFW_KEY_MINUS, GLFW.GLFW_KEY_EQUAL}, "`1234567890-=");
        keys.add(new KeyCap(GLFW.GLFW_KEY_BACKSPACE, "Backspace", x, y, 2));

        keys.add(new KeyCap(GLFW.GLFW_KEY_TAB, "Tab", 0, y + 1, 1.5F));
        x = keyRow(keys, labels, y + 1, 1.5F, new int[]{GLFW.GLFW_KEY_Q, GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_E, GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_T, GLFW.GLFW_KEY_Y, GLFW.GLFW_KEY_U, GLFW.GLFW_KEY_I, GLFW.GLFW_KEY_O,
            GLFW.GLFW_KEY_P, GLFW.GLFW_KEY_LEFT_BRACKET, GLFW.GLFW_KEY_RIGHT_BRACKET}, "QWERTYUIOP[]");
        if (iso) {
            keys.add(new KeyCap(GLFW.GLFW_KEY_ENTER, "Enter", 13.75F, y + 1, 1.25F, 2));
        } else {
            keys.add(new KeyCap(GLFW.GLFW_KEY_BACKSLASH, label(labels, GLFW.GLFW_KEY_BACKSLASH, "\\"), x, y + 1, 1.5F));
        }

        keys.add(new KeyCap(GLFW.GLFW_KEY_CAPS_LOCK, "Caps", 0, y + 2, 1.75F));
        x = keyRow(keys, labels, y + 2, 1.75F, new int[]{GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_F, GLFW.GLFW_KEY_G, GLFW.GLFW_KEY_H, GLFW.GLFW_KEY_J, GLFW.GLFW_KEY_K, GLFW.GLFW_KEY_L,
            GLFW.GLFW_KEY_SEMICOLON, GLFW.GLFW_KEY_APOSTROPHE}, "ASDFGHJKL;'");
        if (iso) {
            keys.add(new KeyCap(GLFW.GLFW_KEY_BACKSLASH, label(labels, GLFW.GLFW_KEY_BACKSLASH, "\\"), x, y + 2, 1));
        } else {
            keys.add(new KeyCap(GLFW.GLFW_KEY_ENTER, "Enter", x, y + 2, 2.25F));
        }

        if (iso) {
            keys.add(new KeyCap(GLFW.GLFW_KEY_LEFT_SHIFT, "Shift", 0, y + 3, 1.25F));
            keys.add(new KeyCap(GLFW.GLFW_KEY_WORLD_2, label(labels, GLFW.GLFW_KEY_WORLD_2, "<"), 1.25F, y + 3, 1));
        } else {
            keys.add(new KeyCap(GLFW.GLFW_KEY_LEFT_SHIFT, "Shift", 0, y + 3, 2.25F));
        }
        x = keyRow(keys, labels, y + 3, 2.25F, new int[]{GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V, GLFW.GLFW_KEY_B, GLFW.GLFW_KEY_N, GLFW.GLFW_KEY_M, GLFW.GLFW_KEY_COMMA,
            GLFW.GLFW_KEY_PERIOD, GLFW.GLFW_KEY_SLASH}, "ZXCVBNM,./");
        keys.add(new KeyCap(GLFW.GLFW_KEY_RIGHT_SHIFT, "Shift", x, y + 3, rightShift));
    }

    private static void fullBottomRow(List<KeyCap> keys, float y) {
        float[] widths = {1.25F, 1.25F, 1.25F, 6.25F, 1.25F, 1.25F, 1.25F, 1.25F};
        int[] codes = {GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_LEFT_SUPER, GLFW.GLFW_KEY_LEFT_ALT, GLFW.GLFW_KEY_SPACE, GLFW.GLFW_KEY_RIGHT_ALT, GLFW.GLFW_KEY_RIGHT_SUPER, GLFW.GLFW_KEY_MENU,
            GLFW.GLFW_KEY_RIGHT_CONTROL};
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
        keys.add(new KeyCap(GLFW.GLFW_KEY_NUM_LOCK, "Num", x, y, 1));
        keys.add(new KeyCap(GLFW.GLFW_KEY_KP_DIVIDE, "/", x + 1, y, 1));
        keys.add(new KeyCap(GLFW.GLFW_KEY_KP_MULTIPLY, "*", x + 2, y, 1));
        keys.add(new KeyCap(GLFW.GLFW_KEY_KP_SUBTRACT, "-", x + 3, y, 1));
        keys.add(new KeyCap(GLFW.GLFW_KEY_KP_7, "7", x, y + 1, 1));
        keys.add(new KeyCap(GLFW.GLFW_KEY_KP_8, "8", x + 1, y + 1, 1));
        keys.add(new KeyCap(GLFW.GLFW_KEY_KP_9, "9", x + 2, y + 1, 1));
        keys.add(new KeyCap(GLFW.GLFW_KEY_KP_ADD, "+", x + 3, y + 1, 1, 2));
        keys.add(new KeyCap(GLFW.GLFW_KEY_KP_4, "4", x, y + 2, 1));
        keys.add(new KeyCap(GLFW.GLFW_KEY_KP_5, "5", x + 1, y + 2, 1));
        keys.add(new KeyCap(GLFW.GLFW_KEY_KP_6, "6", x + 2, y + 2, 1));
        keys.add(new KeyCap(GLFW.GLFW_KEY_KP_1, "1", x, y + 3, 1));
        keys.add(new KeyCap(GLFW.GLFW_KEY_KP_2, "2", x + 1, y + 3, 1));
        keys.add(new KeyCap(GLFW.GLFW_KEY_KP_3, "3", x + 2, y + 3, 1));
        keys.add(new KeyCap(GLFW.GLFW_KEY_KP_ENTER, "Ent", x + 3, y + 3, 1, 2));
        keys.add(new KeyCap(GLFW.GLFW_KEY_KP_0, "0", x, y + 4, 2));
        keys.add(new KeyCap(GLFW.GLFW_KEY_KP_DECIMAL, ".", x + 2, y + 4, 1));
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
                map.put(GLFW.GLFW_KEY_BACKSLASH, "#");
                map.put(GLFW.GLFW_KEY_WORLD_2, "\\");
            }
            case IT -> {
                map.put(GLFW.GLFW_KEY_GRAVE_ACCENT, "\\");
                map.put(GLFW.GLFW_KEY_MINUS, "'");
                map.put(GLFW.GLFW_KEY_EQUAL, "ì");
                map.put(GLFW.GLFW_KEY_LEFT_BRACKET, "è");
                map.put(GLFW.GLFW_KEY_RIGHT_BRACKET, "+");
                map.put(GLFW.GLFW_KEY_SEMICOLON, "ò");
                map.put(GLFW.GLFW_KEY_APOSTROPHE, "à");
                map.put(GLFW.GLFW_KEY_BACKSLASH, "ù");
                map.put(GLFW.GLFW_KEY_SLASH, "-");
            }
            case DE -> {
                map.put(GLFW.GLFW_KEY_GRAVE_ACCENT, "^");
                map.put(GLFW.GLFW_KEY_MINUS, "ß");
                map.put(GLFW.GLFW_KEY_EQUAL, "´");
                map.put(GLFW.GLFW_KEY_Y, "Z");
                map.put(GLFW.GLFW_KEY_Z, "Y");
                map.put(GLFW.GLFW_KEY_LEFT_BRACKET, "Ü");
                map.put(GLFW.GLFW_KEY_RIGHT_BRACKET, "+");
                map.put(GLFW.GLFW_KEY_SEMICOLON, "Ö");
                map.put(GLFW.GLFW_KEY_APOSTROPHE, "Ä");
                map.put(GLFW.GLFW_KEY_BACKSLASH, "#");
                map.put(GLFW.GLFW_KEY_SLASH, "-");
            }
            case FR -> {
                map.put(GLFW.GLFW_KEY_GRAVE_ACCENT, "²");
                String digits = "&é\"'(-è_çà";
                int[] codes = {GLFW.GLFW_KEY_1, GLFW.GLFW_KEY_2, GLFW.GLFW_KEY_3, GLFW.GLFW_KEY_4, GLFW.GLFW_KEY_5, GLFW.GLFW_KEY_6, GLFW.GLFW_KEY_7, GLFW.GLFW_KEY_8, GLFW.GLFW_KEY_9, GLFW.GLFW_KEY_0};
                for (int i = 0; i < codes.length; i++) {
                    map.put(codes[i], String.valueOf(digits.charAt(i)));
                }
                map.put(GLFW.GLFW_KEY_MINUS, ")");
                map.put(GLFW.GLFW_KEY_Q, "A");
                map.put(GLFW.GLFW_KEY_W, "Z");
                map.put(GLFW.GLFW_KEY_A, "Q");
                map.put(GLFW.GLFW_KEY_Z, "W");
                map.put(GLFW.GLFW_KEY_LEFT_BRACKET, "^");
                map.put(GLFW.GLFW_KEY_RIGHT_BRACKET, "$");
                map.put(GLFW.GLFW_KEY_SEMICOLON, "M");
                map.put(GLFW.GLFW_KEY_APOSTROPHE, "ù");
                map.put(GLFW.GLFW_KEY_BACKSLASH, "*");
                map.put(GLFW.GLFW_KEY_M, ",");
                map.put(GLFW.GLFW_KEY_COMMA, ";");
                map.put(GLFW.GLFW_KEY_PERIOD, ":");
                map.put(GLFW.GLFW_KEY_SLASH, "!");
            }
            case ES -> {
                map.put(GLFW.GLFW_KEY_GRAVE_ACCENT, "º");
                map.put(GLFW.GLFW_KEY_MINUS, "'");
                map.put(GLFW.GLFW_KEY_EQUAL, "¡");
                map.put(GLFW.GLFW_KEY_LEFT_BRACKET, "`");
                map.put(GLFW.GLFW_KEY_RIGHT_BRACKET, "+");
                map.put(GLFW.GLFW_KEY_SEMICOLON, "Ñ");
                map.put(GLFW.GLFW_KEY_APOSTROPHE, "´");
                map.put(GLFW.GLFW_KEY_BACKSLASH, "Ç");
                map.put(GLFW.GLFW_KEY_SLASH, "-");
            }
            default -> {
            }
        }
        return map;
    }
}
