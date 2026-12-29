package it.axonos.stages.model;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SelectorTest {

    private static final Identifier PICKAXE = Identifier.parse("minecraft:iron_pickaxe");

    private static boolean matches(String raw, Identifier id) {
        return Selector.parse(raw).matches(id, tag -> tag.toString().equals("c:tools"), PICKAXE);
    }

    @Test
    void parsesEveryForm() {
        assertEquals("minecraft:stone", Selector.parse("stone").toString());
        assertEquals("!#c:ingots/steel", Selector.parse(" !#c:ingots/steel ").toString());
        assertEquals("@create", Selector.parse("@create").toString());
        assertEquals("output:minecraft:iron_pickaxe", Selector.parse("output:minecraft:iron_pickaxe").toString());
        assertEquals(Selector.Kind.ID, Selector.parse("output:thing").kind());
    }

    @Test
    void rejectsBrokenInput() {
        assertNull(Selector.parse(null));
        assertNull(Selector.parse(""));
        assertNull(Selector.parse("@"));
        assertNull(Selector.parse("#"));
        assertNull(Selector.parse("bad id"));
    }

    @Test
    void matchesByKind() {
        Identifier recipe = Identifier.parse("create:pick");
        assertTrue(matches("create:pick", recipe));
        assertTrue(matches("@create", recipe));
        assertTrue(matches("#c:tools", recipe));
        assertTrue(matches("output:minecraft:iron_pickaxe", recipe));
        assertFalse(matches("@minecraft", recipe));
        assertFalse(matches("#c:ores", recipe));
    }

    @Test
    void matchesWholeProcess() {
        Selector selector = Selector.parse("type:create:mixing");
        Identifier id = Identifier.parse("create:mixing/andesite_alloy");
        assertEquals("type:create:mixing", selector.toString());
        assertTrue(selector.matches(id, tag -> false, null, Identifier.parse("create:mixing")));
        assertFalse(selector.matches(id, tag -> false, null, Identifier.parse("create:pressing")));
        assertFalse(selector.matches(id, tag -> false, null));
    }
}
