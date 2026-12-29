package it.axonos.keybinds.model;

import com.mojang.blaze3d.platform.InputConstants;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

import static it.axonos.keybinds.model.TestEntries.*;
import static org.junit.jupiter.api.Assertions.*;

class ConflictResolverTest {

    @Test
    void protectedVanillaKeyIsNeverMoved() {
         
        KeybindEntry mod = entry("key.mod.dash", "key.categories.mod", W);
        KeybindEntry forward = entry("key.forward", "key.categories.movement", W);

        List<KeyChange> changes = ConflictResolver.resolve(List.of(mod, forward), ConflictRule.SAME_KEY);

        assertEquals(1, changes.size());
        assertSame(mod, changes.get(0).entry());
        assertEquals(key(W), forward.stagedKey());
        assertNotEquals(key(W), mod.stagedKey());
        assertFalse(mod.isUnbound());
        assertTrue(mod.isDirty(), "changes are only staged");
        assertEquals(0, KeybindConflictIndex.build(List.of(mod, forward), ConflictRule.SAME_KEY).stats().conflictingBinds());
    }

    @Test
    void firstRegisteredModKeepsKeyAndOthersGetFreePoolKeys() {
        KeybindEntry zoom = entry("key.xaero_zoom", "key.categories.xaero", F);
        KeybindEntry torch = entry("key.dynlights.toggle", "key.categories.dynlights", F);
        KeybindEntry radial = entry("key.axon.radial", "key.categories.axon", R);

        ConflictResolver.resolve(List.of(zoom, torch, radial), ConflictRule.SAME_KEY);

        assertEquals(key(F), zoom.stagedKey());
         
        assertEquals(key(GLFW.GLFW_KEY_G), torch.stagedKey());
        assertEquals(key(R), radial.stagedKey());
    }

    @Test
    void twoProtectedKeysInConflictAreLeftAlone() {
        KeybindEntry jump = entry("key.jump", "key.categories.movement", GLFW.GLFW_KEY_SPACE);
        KeybindEntry sneak = entry("key.sneak", "key.categories.movement", GLFW.GLFW_KEY_SPACE);
        assertTrue(ConflictResolver.resolve(List.of(jump, sneak), ConflictRule.SAME_KEY).isEmpty());
    }

    @Test
    void unbindsWhenThePoolIsExhausted() {
        List<KeybindEntry> entries = new ArrayList<>();
         
        int i = 0;
        for (InputConstants.Key key : SafeKeyPool.keys()) {
            entries.add(entry("key.filler." + i++, "key.categories.mod", key, key));
        }
        KeybindEntry first = entry("key.mod.first", "key.categories.mod", GLFW.GLFW_KEY_HOME);
        KeybindEntry second = entry("key.mod.second", "key.categories.mod", GLFW.GLFW_KEY_HOME);
        entries.add(first);
        entries.add(second);

        ConflictResolver.resolve(entries, ConflictRule.SAME_KEY);

        assertEquals(key(GLFW.GLFW_KEY_HOME), first.stagedKey());
        assertTrue(second.isUnbound());
    }

    @Test
    void autoBindFillsUnassignedWithFreeKeys() {
        KeybindEntry radial = entry("key.axon.radial", "key.categories.axon", R);
        KeybindEntry a = unbound("key.mod.a", "key.categories.mod");
        KeybindEntry b = unbound("key.mod.b", "key.categories.mod");

        List<KeyChange> changes = AutoBindService.autoBind(List.of(radial, a, b));

        assertEquals(2, changes.size());
        assertEquals(key(F), a.stagedKey(), "R is taken, F is the next pool key");
        assertEquals(key(GLFW.GLFW_KEY_G), b.stagedKey());
        assertEquals(0, KeybindConflictIndex.build(List.of(radial, a, b), ConflictRule.SAME_KEY).stats().conflictingBinds());
    }

    @Test
    void autoBindRespectsFilter() {
        KeybindEntry a = unbound("key.mod.a", "key.categories.mod");
        KeybindEntry b = unbound("key.other.b", "key.categories.other");
        AutoBindService.autoBind(List.of(a, b), e -> e.category().equals("key.categories.other"));
        assertTrue(a.isUnbound());
        assertFalse(b.isUnbound());
    }

    private static final ConflictRule KEY_OR_MODIFIER = (a, b) -> ConflictRule.SAME_KEY.conflicts(a, b)
        || a != b && (a.modifierKeys().contains(b.stagedKey()) || b.modifierKeys().contains(a.stagedKey()));

    @Test
    void dropsTheModifierWhenItIsWhatClashes() {
        KeybindEntry sprint = entry("key.sprint", "key.categories.movement", GLFW.GLFW_KEY_LEFT_CONTROL);
        KeybindEntry mod = withModifier("key.mod.tool", "key.categories.mod", GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_LEFT_CONTROL);

        ConflictResolver.resolve(List.of(mod, sprint), KEY_OR_MODIFIER);

        assertTrue(mod.modifierKeys().isEmpty());
        assertTrue(mod.dropsModifiers());
        assertEquals(key(R), mod.stagedKey());
        assertEquals(key(GLFW.GLFW_KEY_LEFT_CONTROL), sprint.stagedKey());
        assertEquals(0, KeybindConflictIndex.build(List.of(mod, sprint), KEY_OR_MODIFIER).stats().conflictingBinds());

        mod.discard();
        assertEquals(List.of(key(GLFW.GLFW_KEY_LEFT_CONTROL)), mod.modifierKeys());
        assertEquals(key(GLFW.GLFW_KEY_X), mod.stagedKey());
    }

    @Test
    void keepsTheModifierWhenOnlyTheKeyClashes() {
        KeybindEntry first = withModifier("key.mod.first", "key.categories.mod", GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_LEFT_ALT);
        KeybindEntry second = withModifier("key.mod.second", "key.categories.mod", GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_LEFT_ALT);

        ConflictResolver.resolve(List.of(first, second), KEY_OR_MODIFIER);

        assertNotEquals(first.stagedKey(), second.stagedKey());
        assertEquals(List.of(key(GLFW.GLFW_KEY_LEFT_ALT)), second.modifierKeys());
    }

    @Test
    void resettingAfterADroppedModifierRestoresTheDefaultOne() {
        KeybindEntry mod = withModifier("key.mod.tool", "key.categories.mod", GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_LEFT_CONTROL);
        mod.stageWithoutModifiers(key(R));
        assertFalse(mod.isStagedAtDefault());
        mod.markSaved();

        mod.stage(mod.defaultKey());

        assertTrue(mod.isStagedAtDefault());
        assertEquals(List.of(key(GLFW.GLFW_KEY_LEFT_CONTROL)), mod.modifierKeys());
    }
}
