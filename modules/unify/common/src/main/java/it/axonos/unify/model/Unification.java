package it.axonos.unify.model;

import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;


public final class Unification {

    public static final Unification NONE = new Unification(java.util.List.of(), Map.of());

    private final Map<String, String> tagOfItem = new HashMap<>();
    private final Map<String, String> chosenOfTag = new HashMap<>();
    private final Map<String, String> replacements = new HashMap<>();

    public Unification(Collection<MaterialGroup> groups, Map<String, String> choices) {
        for (MaterialGroup group : groups) {
            String chosen = choices.get(group.tag());
            if (chosen == null || !group.items().contains(chosen)) {
                continue;
            }
            chosenOfTag.put(group.tag(), chosen);
            for (String item : group.items()) {
                if (tagOfItem.putIfAbsent(item, group.tag()) == null && !item.equals(chosen)) {
                    replacements.put(item, chosen);
                }
            }
        }
        replacements.replaceAll((item, chosen) -> replacements.getOrDefault(chosen, chosen));
        replacements.entrySet().removeIf(entry -> entry.getKey().equals(entry.getValue()));
    }

    public boolean isEmpty() {
        return chosenOfTag.isEmpty();
    }

    public int size() {
        return chosenOfTag.size();
    }

    public Map<String, String> replacements() {
        return replacements;
    }

    @Nullable
    public String tagOf(String item) {
        return tagOfItem.get(item);
    }

    @Nullable
    public String chosenOf(String tag) {
        return chosenOfTag.get(tag);
    }

    public String replace(String item) {
        return replacements.getOrDefault(item, item);
    }
}
