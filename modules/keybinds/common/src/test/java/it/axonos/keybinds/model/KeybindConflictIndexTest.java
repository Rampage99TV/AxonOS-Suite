package it.axonos.keybinds.model;

import com.mojang.blaze3d.platform.InputConstants;
import org.junit.jupiter.api.Test;

import java.util.List;

import static it.axonos.keybinds.model.TestEntries.*;
import static org.junit.jupiter.api.Assertions.*;

class KeybindConflictIndexTest {

    @Test
    void countsConflictsAndIgnoresUnbound() {
        KeybindEntry zoom = entry("key.xaero_zoom", "key.categories.xaero", F);
        KeybindEntry torch = entry("key.dynlights.toggle", "key.categories.dynlights", F);
        KeybindEntry radial = entry("key.axon.radial", "key.categories.axon", R);
        KeybindEntry a = unbound("key.mod.a", "key.categories.mod");
        KeybindEntry b = unbound("key.mod.b", "key.categories.mod");

        KeybindConflictIndex index = KeybindConflictIndex.build(List.of(zoom, torch, radial, a, b), ConflictRule.SAME_KEY);

        assertEquals(2, zoom.conflictGroupSize());
        assertEquals(1, torch.conflictPartners());
        assertFalse(radial.hasConflict());
        assertFalse(a.hasConflict(), "two unbound actions never conflict");
        assertTrue(index.isConflicting(key(F)));
        assertFalse(index.isConflicting(key(R)));
        assertEquals(2, index.countOn(key(F)));
        assertEquals(0, index.countOn(InputConstants.UNKNOWN));
        assertTrue(index.isFree(key(TestEntries.W)));

        KeybindStats stats = index.stats();
        assertEquals(5, stats.total());
        assertEquals(1, stats.conflictingKeys());
        assertEquals(2, stats.conflictingBinds());
        assertEquals(2, stats.unassigned());
        assertEquals(0, stats.modified());
        assertEquals(0, stats.dirty());
    }

    @Test
    void stagingTracksDirtyAndModified() {
        KeybindEntry radial = entry("key.axon.radial", "key.categories.axon", R);
        radial.stage(key(F));
        assertTrue(radial.isDirty());
        assertTrue(radial.isModified());
        radial.discard();
        assertFalse(radial.isDirty());
        assertFalse(radial.isModified());
    }

    @Test
    void customRuleCanIgnoreConflicts() {
        KeybindEntry gui = entry("key.mod.gui", "key.categories.mod", F);
        KeybindEntry game = entry("key.mod.game", "key.categories.mod", F);
         
        KeybindConflictIndex index = KeybindConflictIndex.build(List.of(gui, game), (x, y) -> false);
        assertFalse(gui.hasConflict());
        assertEquals(0, index.stats().conflictingKeys());
        assertEquals(2, index.countOn(key(F)));
    }
}
