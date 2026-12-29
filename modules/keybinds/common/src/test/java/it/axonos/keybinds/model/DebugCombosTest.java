package it.axonos.keybinds.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static it.axonos.keybinds.model.TestEntries.*;
import static org.junit.jupiter.api.Assertions.*;

class DebugCombosTest {

    private static final String MOVEMENT = "key.category.minecraft.movement";
    private static final int A = com.mojang.blaze3d.platform.InputConstants.KEY_A;
    private static final int F3 = com.mojang.blaze3d.platform.InputConstants.KEY_F3;

    @Test
    void comboDoesNotConflictWithRegularAction() {
        KeybindEntry strafe = entry("key.left", MOVEMENT, A);
        KeybindEntry reload = entry("key.debug.reloadChunk", DebugCombos.CATEGORY, A);

        KeybindConflictIndex index = KeybindConflictIndex.build(List.of(strafe, reload),
            ConflictRule.withDebugCombos(ConflictRule.SAME_KEY));

        assertFalse(strafe.hasConflict());
        assertFalse(reload.hasConflict());
        assertFalse(index.isConflicting(key(A)));
        assertEquals(2, index.countOn(key(A)), "both actions still live on A");
    }

    @Test
    void combosOnTheSameKeyConflict() {
        KeybindEntry reload = entry("key.debug.reloadChunk", DebugCombos.CATEGORY, A);
        KeybindEntry hitboxes = entry("key.debug.showHitboxes", DebugCombos.CATEGORY, A);

        KeybindConflictIndex.build(List.of(reload, hitboxes), ConflictRule.withDebugCombos(ConflictRule.SAME_KEY));

        assertEquals(2, reload.conflictGroupSize());
    }

    @Test
    void overlayAndModifierShareF3ButRegularActionsOnF3Conflict() {
        KeybindEntry overlay = entry(DebugCombos.OVERLAY, DebugCombos.CATEGORY, F3);
        KeybindEntry modifier = entry(DebugCombos.MODIFIER, DebugCombos.CATEGORY, F3);
        KeybindEntry modAction = entry("key.mod.map", "key.category.mod.main", F3);

        KeybindConflictIndex.build(List.of(overlay, modifier, modAction),
            ConflictRule.withDebugCombos(ConflictRule.SAME_KEY));

        assertTrue(modAction.hasConflict());
        assertEquals(1, overlay.conflictPartners(), "only the mod action, not the debug modifier");
        assertEquals(1, modifier.conflictPartners());
    }

    @Test
    void resolverLeavesComboAndRegularActionAlone() {
        KeybindEntry strafe = entry("key.left", MOVEMENT, A);
        KeybindEntry reload = entry("key.debug.reloadChunk", DebugCombos.CATEGORY, A);

        assertTrue(ConflictResolver.resolve(List.of(strafe, reload),
            ConflictRule.withDebugCombos(ConflictRule.SAME_KEY)).isEmpty());
    }
}
