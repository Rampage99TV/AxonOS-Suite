package it.axonos.unify.model;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;


public record MaterialGroup(String tag, List<String> items) {

    public MaterialGroup {
        items = List.copyOf(items);
    }

    public String form() {
        return path().substring(0, path().indexOf('/'));
    }

    public String material() {
        return path().substring(path().indexOf('/') + 1);
    }

    public String formName() {
        return pretty(form());
    }

    public String materialName() {
        return pretty(material());
    }

    private String path() {
        return tag.substring(tag.indexOf(':') + 1);
    }

    private static String pretty(String path) {
        String words = Arrays.stream(path.split("[_/]")).filter(word -> !word.isEmpty()).collect(Collectors.joining(" "));
        return words.isEmpty() ? path : words.substring(0, 1).toUpperCase(Locale.ROOT) + words.substring(1);
    }

    public static String namespace(String id) {
        int colon = id.indexOf(':');
        return colon < 0 ? "minecraft" : id.substring(0, colon);
    }
}
