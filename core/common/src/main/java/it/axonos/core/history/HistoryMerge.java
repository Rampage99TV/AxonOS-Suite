package it.axonos.core.history;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import it.axonos.core.config.AxonConfigManager;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;


public final class HistoryMerge {

    private static final int MAX_VALUE_LENGTH = 60;

    public static final class Conflict extends Exception {

        private Conflict() {
            super("The content changed in the meantime");
        }
    }

    private HistoryMerge() {
    }

    @Nullable
    public static String merge(@Nullable String current, @Nullable String from, @Nullable String to, HistoryModule.Merging merging) throws Conflict {
        JsonElement now = parse(current);
        JsonElement expected = parse(from);
        JsonElement target = parse(to);
        if (Objects.equals(current, to) || current != null && to != null && now != null && now.equals(target)) {
            return current;
        }
        if (Objects.equals(current, from) || current != null && from != null && now != null && now.equals(expected)) {
            return to;
        }
        boolean someMissing = current == null || from == null || to == null;
        boolean unreadable = current != null && now == null || from != null && expected == null || to != null && target == null;
        if (merging == HistoryModule.Merging.NEVER || unreadable || someMissing && merging != HistoryModule.Merging.ALWAYS) {
            throw new Conflict();
        }
        JsonElement merged = mergeElement(now, expected, target);
        return merged == null ? null : AxonConfigManager.GSON.toJson(merged) + System.lineSeparator();
    }

    @Nullable
    private static JsonElement parse(@Nullable String text) {
        if (text == null) {
            return null;
        }
        try {
            return JsonParser.parseString(text);
        } catch (JsonParseException e) {
            return null;
        }
    }

    @Nullable
    private static JsonElement mergeElement(@Nullable JsonElement now, @Nullable JsonElement from, @Nullable JsonElement to) throws Conflict {
        if (Objects.equals(from, to) || Objects.equals(now, to)) {
            return now;
        }
        if (Objects.equals(now, from)) {
            return to;
        }
        if (areObjects(now, from, to)) {
            return mergeObjects(object(now), object(from), object(to));
        }
        if (isList(now) && isList(from) && isList(to)) {
            return mergeLists(list(now), list(from), list(to));
        }
        throw new Conflict();
    }

    private static JsonObject mergeObjects(JsonObject now, JsonObject from, JsonObject to) throws Conflict {
        Set<String> keys = new LinkedHashSet<>(from.keySet());
        keys.addAll(to.keySet());
        JsonObject result = now.deepCopy();
        for (String key : keys) {
            JsonElement merged = mergeElement(now.get(key), from.get(key), to.get(key));
            if (merged == null) {
                result.remove(key);
            } else {
                result.add(key, merged);
            }
        }
        return result;
    }

    private static JsonArray mergeLists(Set<JsonElement> now, Set<JsonElement> from, Set<JsonElement> to) {
        Set<JsonElement> values = new LinkedHashSet<>(now);
        from.stream().filter(value -> !to.contains(value)).forEach(values::remove);
        to.stream().filter(value -> !from.contains(value)).forEach(values::add);
        JsonArray result = new JsonArray();
        values.forEach(result::add);
        return result;
    }

    private static boolean areObjects(@Nullable JsonElement... elements) {
        for (JsonElement element : elements) {
            if (element != null && !element.isJsonObject()) {
                return false;
            }
        }
        return true;
    }

    private static boolean isList(@Nullable JsonElement element) {
        if (element == null) {
            return true;
        }
        if (!element.isJsonArray()) {
            return false;
        }
        for (JsonElement value : element.getAsJsonArray()) {
            if (!value.isJsonPrimitive()) {
                return false;
            }
        }
        return true;
    }

    private static JsonObject object(@Nullable JsonElement element) {
        return element == null ? new JsonObject() : element.getAsJsonObject();
    }

    private static Set<JsonElement> list(@Nullable JsonElement element) {
        Set<JsonElement> values = new LinkedHashSet<>();
        if (element != null) {
            element.getAsJsonArray().forEach(values::add);
        }
        return values;
    }

    public static List<String> describe(List<HistoryChange> changes) {
        List<String> lines = new ArrayList<>();
        for (HistoryChange change : changes) {
            describe("", parse(change.before()), parse(change.after()), lines);
        }
        return lines;
    }

    private static void describe(String name, @Nullable JsonElement before, @Nullable JsonElement after, List<String> lines) {
        if (Objects.equals(before, after)) {
            return;
        }
        if (areObjects(before, after)) {
            Set<String> keys = new LinkedHashSet<>(object(before).keySet());
            keys.addAll(object(after).keySet());
            keys.forEach(key -> describe(key, object(before).get(key), object(after).get(key), lines));
            return;
        }
        String label = name.isEmpty() ? "" : name + ": ";
        if (isList(before) && isList(after) && !list(before).equals(list(after))) {
            Set<JsonElement> old = list(before);
            Set<JsonElement> fresh = list(after);
            old.stream().filter(value -> !fresh.contains(value) && !isBlank(value)).forEach(value -> lines.add("- " + label + shown(value)));
            fresh.stream().filter(value -> !old.contains(value) && !isBlank(value)).forEach(value -> lines.add("+ " + label + shown(value)));
            return;
        }
        if (before == null && isEmpty(after) || after == null && isEmpty(before)) {
            return;
        }
        if (before == null) {
            lines.add(label + shown(after));
        } else if (after == null) {
            lines.add("- " + label + shown(before));
        } else {
            lines.add(label + shown(before) + " -> " + shown(after));
        }
    }

    private static boolean isEmpty(JsonElement value) {
        return value.isJsonPrimitive() ? isBlank(value) || value.getAsString().equals("false") : value.isJsonArray() && value.getAsJsonArray().isEmpty();
    }

    private static boolean isBlank(JsonElement value) {
        return value.getAsString().isBlank();
    }

    private static String shown(@Nullable JsonElement value) {
        String text = value == null ? "" : value.isJsonPrimitive() ? value.getAsString() : value.toString();
        return text.length() > MAX_VALUE_LENGTH ? text.substring(0, MAX_VALUE_LENGTH) + "..." : text;
    }
}
