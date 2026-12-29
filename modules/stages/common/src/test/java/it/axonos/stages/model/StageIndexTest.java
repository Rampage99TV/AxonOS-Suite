package it.axonos.stages.model;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StageIndexTest {

    private static StageDefinition stage(String id, String... items) {
        StageDefinition stage = new StageDefinition();
        stage.id = id;
        stage.locks.items.addAll(List.of(items));
        return stage;
    }

    private static List<String> find(StageIndex index, String id) {
        return index.find(LockType.ITEMS, ResourceLocation.parse(id), tag -> false, null).stream().map(stage -> stage.id).toList();
    }

    @Test
    void everyMatchingStageIsReturned() {
        StageIndex index = new StageIndex(List.of(stage("a", "@create"), stage("b", "create:shaft"), stage("c", "minecraft:stone")));
        assertEquals(List.of("a", "b"), find(index, "create:shaft"));
    }

    @Test
    void exclusionsWinRegardlessOfOrder() {
        StageIndex index = new StageIndex(List.of(stage("a", "!create:shaft", "@create")));
        assertEquals(List.of(), find(index, "create:shaft"));
        assertEquals(List.of("a"), find(index, "create:cogwheel"));
    }

    @Test
    void invalidEntriesAndLoneExclusionsLockNothing() {
        StageIndex index = new StageIndex(List.of(stage("a", "not valid", "!minecraft:stone")));
        assertFalse(index.hasRules(LockType.ITEMS));
        assertFalse(index.hasRules(LockType.RECIPES));
        assertTrue(find(index, "minecraft:dirt").isEmpty());
    }

    @Test
    void lockedModAlsoLocksItsMachines() {
        StageDefinition stage = new StageDefinition();
        stage.id = "a";
        stage.locks.recipes.addAll(List.of("@mekanism", "@minecraft", "!minecraft:gold_ingot"));
        StageIndex index = new StageIndex(List.of(stage));
        ResourceLocation iron = ResourceLocation.parse("create:iron_ingot");
        ResourceLocation gold = ResourceLocation.parse("minecraft:gold_ingot");
        assertEquals(List.of(stage), index.find(LockType.RECIPES, iron, tag -> false, null, null, "mekanism"));
        assertEquals(List.of(), index.find(LockType.RECIPES, iron, tag -> false, null, null, "create"));
        assertEquals(List.of(), index.find(LockType.RECIPES, gold, tag -> false, null, null, "mekanism"));
        assertEquals(List.of("mekanism"), List.copyOf(index.lockedMachines().keySet()));
    }
}
