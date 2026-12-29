package it.axonos.items.model;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;


class ItemRulesTest {

    private static final Set<Identifier> ITEMS = ids("minecraft:stick", "minecraft:bow", "a:gear", "a:ingot", "b:ingot");
    private static final Map<Identifier, Collection<Identifier>> TAGS =
        Map.of(Identifier.parse("c:ingots"), ids("a:ingot", "b:ingot"));
    private static final Function<Identifier, Collection<Identifier>> LOOKUP = tag -> TAGS.getOrDefault(tag, List.of());

    private static Set<Identifier> ids(String... ids) {
        return List.of(ids).stream().map(Identifier::parse).collect(Collectors.toSet());
    }

    private static void set(ItemRules rules, String target, boolean enabled) {
        if (enabled) {
            rules.enable(ItemSelector.parse(target), ITEMS, LOOKUP);
        } else {
            rules.disable(ItemSelector.parse(target), ITEMS, LOOKUP);
        }
    }

    @Test
    void disablesItemsTagsAndMods() {
        ItemRules rules = new ItemRules();
        set(rules, "minecraft:stick", false);
        assertEquals(ids("minecraft:stick"), rules.resolve(ITEMS, LOOKUP));
        set(rules, "#c:ingots", false);
        assertEquals(ids("minecraft:stick", "a:ingot", "b:ingot"), rules.resolve(ITEMS, LOOKUP));
        set(rules, "@a", false);
        assertEquals(ids("minecraft:stick", "a:ingot", "b:ingot", "a:gear"), rules.resolve(ITEMS, LOOKUP));
    }

    @Test
    void enablingOneItemOfADisabledModAddsAnException() {
        ItemRules rules = new ItemRules();
        set(rules, "@a", false);
        set(rules, "a:gear", true);
        assertEquals(List.of("@a", "!a:gear"), rules.rules());
        assertEquals(ids("a:ingot"), rules.resolve(ITEMS, LOOKUP));
        set(rules, "a:gear", false);
        assertEquals(List.of("@a"), rules.rules());
    }

    @Test
    void enablingAModClearsItsItems() {
        ItemRules rules = new ItemRules();
        set(rules, "a:gear", false);
        set(rules, "a:ingot", false);
        set(rules, "@a", true);
        assertEquals(List.of(), rules.rules());
    }

    @Test
    void keepsRulesOfMissingItemsAndSurvivesJson() {
        ItemRules rules = new ItemRules();
        set(rules, "gone:thing", false);
        set(rules, "minecraft:bow", false);
        rules.setDeleteOwned(true);
        ItemRules copy = ItemRules.fromJson(rules.toJson());
        assertEquals(rules.rules(), copy.rules());
        assertEquals(true, copy.deleteOwned());
    }

    @Test
    void rejectsWhatIsNotASelector() {
        assertNull(ItemSelector.parse(""));
        assertNull(ItemSelector.parse("@"));
        assertNull(ItemSelector.parse("not an id"));
        assertEquals("!minecraft:stick", ItemSelector.parse(" !Stick ").toString());
    }
}
