package it.axonos.stages.model;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SelectorTest {

    private static final ResourceLocation PICKAXE = ResourceLocation.parse("minecraft:iron_pickaxe");

    private static boolean matches(String raw, ResourceLocation id) {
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
        ResourceLocation recipe = ResourceLocation.parse("create:pick");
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
        ResourceLocation id = ResourceLocation.parse("create:mixing/andesite_alloy");
        assertEquals("type:create:mixing", selector.toString());
        assertTrue(selector.matches(id, tag -> false, null, ResourceLocation.parse("create:mixing")));
        assertFalse(selector.matches(id, tag -> false, null, ResourceLocation.parse("create:pressing")));
        assertFalse(selector.matches(id, tag -> false, null));
    }
}
