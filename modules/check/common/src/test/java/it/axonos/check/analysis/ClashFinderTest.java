package it.axonos.check.analysis;

import it.axonos.check.analysis.RecipeFacts.Shape;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


class ClashFinderTest {

    private static final Set<String> NONE = Set.of();
    private static final Set<String> PLANKS = Set.of("oak", "birch");
    private static final Set<String> OAK = Set.of("oak");
    private static final Set<String> STONE = Set.of("stone");

    private static RecipeFacts recipe(String id, Shape shape, int width, String output, List<Set<String>> slots) {
        return new RecipeFacts("test:" + id, "minecraft:crafting", shape, width, slots, Set.of(output), output, "", output);
    }

    private static RecipeFacts machine(String id, String input, String output) {
        return new RecipeFacts(id.indexOf(':') < 0 ? "test:" + id : id, "test:machine", Shape.OPAQUE, 0, List.of(), Set.of(output), output, input, output);
    }

    @Test
    void tagOverlapClashes() {
        List<Finding> found = ClashFinder.find(List.of(recipe("a", Shape.SHAPED, 2, "x", List.of(PLANKS, STONE)),
            recipe("b", Shape.SHAPED, 2, "y", List.of(OAK, STONE)), recipe("c", Shape.SHAPED, 2, "z", List.of(STONE, STONE))));
        assertEquals(1, found.size());
        assertEquals(Finding.Reason.DIFFERENT_RESULT, found.get(0).reason());
        assertEquals(List.of("test:a|x", "test:b|y"), found.get(0).details());
    }

    @Test
    void mirroredShapeClashes() {
        assertTrue(ClashFinder.overlaps(recipe("a", Shape.SHAPED, 2, "x", List.of(OAK, STONE, OAK, NONE)),
            recipe("b", Shape.SHAPED, 2, "y", List.of(STONE, OAK, NONE, OAK))));
    }

    @Test
    void positionMattersOnlyForShapedRecipes() {
        RecipeFacts row = recipe("a", Shape.SHAPED, 1, "x", List.of(OAK, STONE));
        assertEquals(0, ClashFinder.find(List.of(row, recipe("b", Shape.SHAPED, 1, "y", List.of(STONE, OAK)))).size());
        assertEquals(1, ClashFinder.find(List.of(row, recipe("b", Shape.SHAPELESS, 0, "y", List.of(STONE, OAK)))).size());
    }

    @Test
    void repeatedIngredientsCount() {
        assertEquals(0, ClashFinder.find(List.of(recipe("a", Shape.SHAPELESS, 0, "x", List.of(OAK, OAK)),
            recipe("b", Shape.SHAPELESS, 0, "y", List.of(OAK, STONE)))).size());
    }

    @Test
    void sameResultIsReportedAsDuplicate() {
        List<Finding> found = ClashFinder.find(List.of(machine("a", "{in:1}", "x"), machine("other:b", "{in:1}", "x"), machine("c", "{in:2}", "x")));
        assertEquals(1, found.size());
        assertEquals(Finding.Reason.SAME_RESULT, found.get(0).reason());
    }

    @Test
    void weightedDuplicatesOfOneModAreSkipped() {
        assertEquals(0, ClashFinder.find(List.of(machine("a", "{in:1}", "x"), machine("b", "{in:1}", "x"))).size());
    }

    @Test
    void machinesWhereTheResultIsChosenAreSkipped() {
        List<RecipeFacts> recipes = new ArrayList<>();
        for (int input = 0; input < 4; input++) {
            recipes.add(machine("a" + input, "{in:" + input + "}", "x"));
            recipes.add(machine("b" + input, "{in:" + input + "}", "y"));
        }
        assertEquals(0, ClashFinder.find(recipes).size());
    }

    @Test
    void machineWithOneInputForEveryResultIsSkipped() {
        assertEquals(0, ClashFinder.find(List.of(machine("a", "{in:1}", "x"), machine("b", "{in:1}", "y"), machine("c", "{in:1}", "z"))).size());
        assertEquals(1, ClashFinder.find(List.of(machine("a", "{in:1}", "x"), machine("b", "{in:1}", "y"))).size());
    }
}
