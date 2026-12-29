package it.axonos.stages.client;

import it.axonos.stages.model.StageIndex;

import java.util.Collection;
import java.util.Set;


public final class ClientStages {

    private static volatile StageIndex index = StageIndex.EMPTY;
    private static volatile Set<String> unlocked = Set.of();

    private ClientStages() {
    }

    public static StageIndex index() {
        return index;
    }

    public static boolean has(String stage) {
        return unlocked.contains(stage);
    }

    public static void setDefinitions(StageIndex newIndex) {
        index = newIndex;
    }

    public static void setUnlocked(Collection<String> stages) {
        unlocked = Set.copyOf(stages);
    }

    public static void clear() {
        index = StageIndex.EMPTY;
        unlocked = Set.of();
    }
}
