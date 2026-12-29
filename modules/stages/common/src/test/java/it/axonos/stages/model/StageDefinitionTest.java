package it.axonos.stages.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StageDefinitionTest {

    @Test
    void readsPartialFiles() {
        StageDefinition stage = StageDefinition.fromJson("{\"name\":\"Iron\",\"locks\":{\"items\":[\"minecraft:iron_ingot\",null,\"\"]}}");
        assertEquals("Iron", stage.displayName());
        assertEquals(List.of("minecraft:iron_ingot"), stage.locks.items);
        assertTrue(stage.locks.recipes.isEmpty());
        assertEquals(StageDefinition.Mode.ALL, stage.unlock.mode);
        assertFalse(stage.global);
    }

    @Test
    void roundTripsConditions() {
        StageDefinition stage = new StageDefinition();
        stage.id = "iron";
        stage.unlock.mode = StageDefinition.Mode.ANY;
        stage.unlock.conditions.add(new UnlockCondition(UnlockCondition.Type.KILL, "minecraft:zombie", 5));
        String json = stage.toJson().toString();
        assertTrue(json.contains("\"type\":\"kill\"") && json.contains("\"mode\":\"any\""), json);
        StageDefinition copy = StageDefinition.fromJson(json);
        assertEquals(5, copy.unlock.conditions.get(0).required());
        assertEquals(UnlockCondition.Type.KILL, copy.unlock.conditions.get(0).type);
    }

    @Test
    void dropsConditionsWithUnknownType() {
        StageDefinition stage = StageDefinition.fromJson(
            "{\"unlock\":{\"conditions\":[{\"type\":\"nope\",\"target\":\"a:b\"},{\"type\":\"craft\",\"target\":\"a:b\"}]}}");
        assertEquals(1, stage.unlock.conditions.size());
    }

    @Test
    void buildsIdsFromNames() {
        assertEquals("iron_age", StageDefinition.slug("  Iron Age! "));
        assertEquals("stage", StageDefinition.slug("???"));
        assertTrue(StageDefinition.isValidId("iron_age"));
        assertFalse(StageDefinition.isValidId("../iron"));
        assertFalse(StageDefinition.isValidId("..hidden"));
    }
}
