package it.axonos.check.analysis;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;


class ObtainGraphTest {

    @Test
    void followsRecipesFromSources() {
        ObtainGraph graph = new ObtainGraph();
        graph.rule(List.of(Set.of("oak_log", "birch_log")), Set.of("planks"));
        graph.rule(List.of(Set.of("planks"), Set.of("planks")), Set.of("stick"));
        graph.source("birch_log");
        graph.solve(Set.of());
        assertTrue(graph.isObtained("stick"));
        assertFalse(graph.isObtained("oak_log"));
    }

    @Test
    void loopWithoutEntryIsUnobtainable() {
        ObtainGraph graph = new ObtainGraph();
        graph.rule(List.of(Set.of("ingot")), Set.of("block"));
        graph.rule(List.of(Set.of("block")), Set.of("ingot"));
        graph.solve(Set.of());
        assertFalse(graph.isObtained("ingot"));
        assertEquals(List.of(Set.of("block")), graph.missingFor("ingot", Set.of("ingot")));
    }

    @Test
    void explainsWithTheClosestRecipe() {
        ObtainGraph graph = new ObtainGraph();
        graph.source("iron");
        graph.rule(List.of(Set.of("a"), Set.of("b")), Set.of("machine"));
        graph.rule(List.of(Set.of("iron"), Set.of("chip")), Set.of("machine"));
        graph.solve(Set.of());
        assertEquals(List.of(Set.of("chip")), graph.missingFor("machine", Set.of("machine")));
    }

    @Test
    void forbiddenItemBreaksTheChain() {
        ObtainGraph graph = new ObtainGraph();
        graph.source("ore");
        graph.forbid("ingot");
        graph.rule(List.of(Set.of("ore")), Set.of("ingot"));
        graph.rule(List.of(Set.of("ingot")), Set.of("gear"));
        graph.solve(Set.of());
        assertFalse(graph.isObtained("ingot"));
        assertFalse(graph.isObtained("gear"));
    }

    @Test
    void ownBlockIsNoExplanation() {
        ObtainGraph graph = new ObtainGraph();
        graph.rule(List.of(Set.of("block/machine")), Set.of("machine"));
        graph.rule(List.of(Set.of("chip"), Set.of("plate")), Set.of("machine"));
        graph.solve(Set.of());
        assertEquals(2, graph.missingFor("machine", Set.of("machine", "block/machine")).size());
    }

    @Test
    void countsWhatOneItemWouldUnlockAndForgetsIt() {
        ObtainGraph graph = new ObtainGraph();
        graph.rule(List.of(Set.of("press")), Set.of("chip"));
        graph.rule(List.of(Set.of("chip")), Set.of("machine", "block/machine"));
        graph.solve(Set.of());
        assertEquals(2, graph.unlockedBy("press"));
        assertEquals(1, graph.unlockedBy("chip"));
        assertEquals(2, graph.unlockedBy("press"));
        assertFalse(graph.isObtained("chip"));
        graph.solve(Set.of("press"));
        assertTrue(graph.isObtained("machine"));
    }
}
