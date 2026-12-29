package it.axonos.keybinds.model;

import com.mojang.blaze3d.platform.InputConstants;
import it.axonos.keybinds.external.ExternalKeybind;
import it.axonos.keybinds.external.ExternalKeybindSource;
import org.junit.jupiter.api.Test;

import java.util.List;

import static it.axonos.keybinds.model.TestEntries.F;
import static it.axonos.keybinds.model.TestEntries.R;
import static it.axonos.keybinds.model.TestEntries.entry;
import static it.axonos.keybinds.model.TestEntries.key;
import static it.axonos.keybinds.model.TestEntries.W;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExternalKeybindEntryTest {

    private static final class FakeBind implements ExternalKeybind {
        private final InputConstants.Key defaultKey;
        private final List<InputConstants.Key> modifiers;
        private final boolean inGame;
        private final boolean inGui;
        private InputConstants.Key key;

        FakeBind(InputConstants.Key key) {
            this(key, List.of(), true, false);
        }

        FakeBind(InputConstants.Key key, List<InputConstants.Key> modifiers, boolean inGame, boolean inGui) {
            this.defaultKey = key;
            this.key = key;
            this.modifiers = modifiers;
            this.inGame = inGame;
            this.inGui = inGui;
        }

        @Override public String id() { return "fake:tps.increment"; }
        @Override public String label() { return "Increment Tps"; }
        @Override public InputConstants.Key defaultKey() { return defaultKey; }
        @Override public InputConstants.Key key() { return key; }
        @Override public List<InputConstants.Key> modifierKeys() { return modifiers; }
        @Override public boolean activeInGame() { return inGame; }
        @Override public boolean activeInGui() { return inGui; }
        @Override public String formattedKey() { return key.getName(); }
        @Override public void setKey(InputConstants.Key key) { this.key = key; }
        @Override public void resetToDefault() { this.key = defaultKey; }
    }

    private static final ExternalKeybindSource SOURCE = new ExternalKeybindSource() {
        @Override public String modName() { return "Fake mod"; }
        @Override public List<ExternalKeybind> keybinds() { return List.of(); }
        @Override public void save() { }
    };

    @Test
    void externalEntryCarriesItsHotkeyAndMod() {
        FakeBind bind = new FakeBind(key(R));
        KeybindEntry entry = KeybindEntry.external(SOURCE, bind, 100);

        assertNull(entry.mapping());
        assertSame(bind, entry.external());
        assertSame(SOURCE, entry.externalSource());
        assertEquals("fake:tps.increment", entry.id());
        assertEquals("Fake mod", entry.modName());
        assertEquals(key(R), entry.stagedKey());
    }

    @Test
    void externalHotkeyConflictsWithVanillaActionOnSameKey() {
        KeybindEntry vanilla = entry("key.example", "key.categories.misc", R);
        KeybindEntry external = KeybindEntry.external(SOURCE, new FakeBind(key(R)), 100);
        KeybindEntry other = KeybindEntry.external(SOURCE, new FakeBind(key(F)), 101);

        KeybindConflictIndex.build(List.of(vanilla, external, other), ConflictRule.SAME_KEY);

        assertTrue(external.hasConflict());
        assertTrue(vanilla.hasConflict());
        assertEquals(0, other.conflictPartners());
    }

    @Test
    void guiOnlyHotkeyDoesNotConflictWithVanillaAction() {
        KeybindEntry vanilla = entry("key.example", "key.categories.misc", R);
        KeybindEntry gui = KeybindEntry.external(SOURCE, new FakeBind(key(R), List.of(), false, true), 100);

        assertFalse(ConflictRule.externalConflict(vanilla, gui));
    }

    @Test
    void comboHotkeyDoesNotConflictWithPlainKey() {
        KeybindEntry plain = KeybindEntry.external(SOURCE, new FakeBind(key(R)), 100);
        KeybindEntry combo = KeybindEntry.external(SOURCE, new FakeBind(key(R), List.of(key(W)), true, false), 101);
        KeybindEntry sameCombo = KeybindEntry.external(SOURCE, new FakeBind(key(R), List.of(key(W)), true, true), 102);

        assertFalse(ConflictRule.externalConflict(plain, combo));
        assertTrue(ConflictRule.externalConflict(combo, sameCombo));
    }

    @Test
    void autoBindSkipsExternalHotkeys() {
        KeybindEntry external = KeybindEntry.external(SOURCE, new FakeBind(InputConstants.UNKNOWN), 100);

        assertTrue(AutoBindService.autoBind(List.of(external)).isEmpty());
        assertTrue(external.isUnbound());
    }

    @Test
    void unboundExternalHotkeysAreNotCountedAsUnassigned() {
        KeybindEntry vanilla = TestEntries.unbound("key.example", "key.categories.misc");
        KeybindEntry external = KeybindEntry.external(SOURCE, new FakeBind(InputConstants.UNKNOWN), 100);

        assertEquals(1, KeybindConflictIndex.build(List.of(vanilla, external), ConflictRule.SAME_KEY).stats().unassigned());
    }
}
