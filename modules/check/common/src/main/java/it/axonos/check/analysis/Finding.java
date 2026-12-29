package it.axonos.check.analysis;

import java.util.List;


public record Finding(Kind kind, Reason reason, String key, String subject, List<String> details, String module, String target, int blocked) {

    public enum Kind {
        UNOBTAINABLE,
        CLASH,
        BROKEN_EDIT
    }

    public enum Reason {
        NO_SOURCE,
        MISSING_INGREDIENT,
        EMPTY_INGREDIENT,
        DIFFERENT_RESULT,
        SAME_RESULT,
        MISSING_MOD,
        MISSING_CONTENT,
        NOT_LOADED
    }

    public static final char SEPARATOR = '|';

    public static Finding unobtainable(String item, Reason reason, List<String> missing, int blocked) {
        return new Finding(Kind.UNOBTAINABLE, reason, item, item, missing, "", "", blocked);
    }

    public static Finding clash(String type, Reason reason, List<RecipeFacts> recipes) {
        List<String> ids = recipes.stream().map(RecipeFacts::id).sorted().toList();
        List<String> details = recipes.stream().sorted(java.util.Comparator.comparing(RecipeFacts::id))
            .map(recipe -> recipe.id() + SEPARATOR + recipe.icon()).toList();
        return new Finding(Kind.CLASH, reason, Fingerprint.of(String.join("\n", ids)), type, details, "recipes", "", 0);
    }

    public static Finding brokenEdit(String module, String target, String name, Reason reason, List<String> missing) {
        return new Finding(Kind.BROKEN_EDIT, reason, module + SEPARATOR + name, name, missing, module, target, 0);
    }

    public String ignoreKey() {
        return kind.name().toLowerCase(java.util.Locale.ROOT) + ":" + key;
    }

    public static String ignoreMod(String mod) {
        return "mod:" + mod;
    }

    public java.util.Set<String> mods() {
        java.util.Set<String> mods = new java.util.TreeSet<>();
        if (kind == Kind.UNOBTAINABLE) {
            mods.add(namespace(subject));
        } else if (kind == Kind.CLASH) {
            details.forEach(detail -> mods.add(namespace(detail)));
        }
        return mods;
    }

    public boolean isIgnored(java.util.Set<String> ignored) {
        if (ignored.contains(ignoreKey())) {
            return true;
        }
        java.util.Set<String> mods = mods();
        return !mods.isEmpty() && mods.stream().allMatch(mod -> ignored.contains(ignoreMod(mod)));
    }

    public static String namespace(String id) {
        int colon = id.indexOf(':');
        return colon < 0 ? "minecraft" : id.substring(0, colon);
    }
}
