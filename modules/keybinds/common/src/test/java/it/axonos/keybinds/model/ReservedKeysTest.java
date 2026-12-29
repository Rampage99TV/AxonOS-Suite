package it.axonos.keybinds.model;

import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.List;

import static it.axonos.keybinds.model.TestEntries.*;
import static org.junit.jupiter.api.Assertions.*;

class ReservedKeysTest {

    private static final int F3 = GLFW.GLFW_KEY_F3;

    @Test
    void reservedKeyIsNeverFree() {
        KeybindConflictIndex index = KeybindConflictIndex.build(List.of(), ConflictRule.SAME_KEY);
        assertFalse(index.isFree(key(F3)));
        assertFalse(index.isFree(key(GLFW.GLFW_KEY_F1)));
        assertTrue(index.isFree(key(GLFW.GLFW_KEY_F4)));
        assertFalse(index.isConflicting(key(F3)), "nothing bound: reserved, not a conflict");
    }

    @Test
    void actionOnReservedKeyConflictsWithVanilla() {
        KeybindEntry map = entry("key.mod.map", "key.categories.mod", F3);
        KeybindConflictIndex index = KeybindConflictIndex.build(List.of(map), ConflictRule.SAME_KEY);

        assertTrue(map.hasConflict());
        assertTrue(index.isConflicting(key(F3)));
        assertEquals(1, index.stats().conflictingBinds());
    }

    @Test
    void resolverMovesActionOffReservedKey() {
        KeybindEntry map = entry("key.mod.map", "key.categories.mod", F3);
        List<KeyChange> changes = ConflictResolver.resolve(List.of(map), ConflictRule.SAME_KEY);

        assertEquals(1, changes.size());
        assertFalse(ReservedKeys.isReserved(map.stagedKey()));
    }
}
