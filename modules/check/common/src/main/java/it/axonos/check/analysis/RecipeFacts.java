package it.axonos.check.analysis;

import java.util.List;
import java.util.Set;


public record RecipeFacts(String id, String type, Shape shape, int width, List<Set<String>> slots, Set<String> outputs, String icon,
                          String inputKey, String outputKey) {

    public enum Shape {
        SHAPED,
        SHAPELESS,
        ORDERED,
        CHOICE,
        OPAQUE
    }

    public List<Set<String>> filledSlots() {
        return slots.stream().filter(slot -> !slot.isEmpty()).toList();
    }
}
