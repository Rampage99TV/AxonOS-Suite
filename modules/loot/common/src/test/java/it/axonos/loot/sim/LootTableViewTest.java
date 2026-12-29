package it.axonos.loot.sim;

import it.axonos.loot.model.LootEditDefinition;
import it.axonos.loot.model.LootEditMode;
import it.axonos.loot.model.LootEntryDefinition;
import it.axonos.loot.model.LootPoolDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LootTableViewTest {

    private static LootTableView.Entry entry(LootTableView.Kind kind, String id, int weight) {
        return new LootTableView.Entry(kind, id, weight, 1, 1, 1.0F, false, 0.0F, false);
    }

    private static LootTableView original() {
        LootTableView.Pool pool = new LootTableView.Pool("main", 1, 3, 0.0F, 1.0F, false, false, false, List.of(
            entry(LootTableView.Kind.ITEM, "minecraft:rotten_flesh", 3),
            entry(LootTableView.Kind.ITEM, "minecraft:bone", 1),
            entry(LootTableView.Kind.TAG, "minecraft:wool", 1)));
        return new LootTableView("minecraft:chests/simple_dungeon", LootCategory.CHESTS, List.of(pool));
    }

    @Test
    void normalizeAddsTheMinecraftNamespaceAndLowersCase() {
        assertEquals("minecraft:diamond", LootTableView.normalize("Diamond "));
        assertEquals("mymod:ore", LootTableView.normalize("mymod:ore"));
        assertEquals("", LootTableView.normalize("  "));
    }

    @Test
    void percentOfUsesThePoolWeight() {
        LootTableView.Pool pool = original().pools().get(0);
        assertEquals(60.0F, pool.entries().get(0).percentOf(pool), 1e-4F);
        assertEquals(20.0F, pool.entries().get(1).percentOf(pool), 1e-4F);
    }

    @Test
    void modifyRemovesItemsAndTagsAndAppendsPools() {
        LootEditDefinition edit = LootEditDefinition.create("minecraft:chests/simple_dungeon", LootEditMode.MODIFY);
        edit.removeItems().add("rotten_flesh");
        edit.removeItems().add("#minecraft:wool");
        LootPoolDefinition added = new LootPoolDefinition();
        added.entries().add(LootEntryDefinition.item("minecraft:diamond", 10, 1, 3));
        edit.addPools().add(added);

        LootTableView result = original().withEdit(edit);

        assertEquals(2, result.pools().size());
        List<LootTableView.Entry> kept = result.pools().get(0).entries();
        assertEquals(1, kept.size());
        assertEquals("minecraft:bone", kept.get(0).id());
        LootTableView.Pool pool = result.pools().get(1);
        assertTrue(pool.added());
        assertEquals("minecraft:diamond", pool.entries().get(0).id());
        assertEquals(1, original().pools().get(0).entries().stream().filter(e -> e.id().equals("minecraft:bone")).count(),
            "the original view is not changed");
    }

    @Test
    void overrideDropsTheOriginalPools() {
        LootEditDefinition edit = LootEditDefinition.create("minecraft:chests/simple_dungeon", LootEditMode.OVERRIDE);
        LootPoolDefinition added = new LootPoolDefinition();
        added.entries().add(LootEntryDefinition.item("minecraft:emerald", 1, 1, 1));
        edit.addPools().add(added);

        LootTableView result = original().withEdit(edit);

        assertEquals(1, result.pools().size());
        assertEquals("minecraft:emerald", result.pools().get(0).entries().get(0).id());
    }

    @Test
    void entryOfClampsInvalidNumbers() {
        LootEntryDefinition definition = LootEntryDefinition.item("Minecraft:Stick", 0, 5, 2);
        definition.type = LootEntryDefinition.TYPE_TAG;
        definition.id = "#minecraft:logs";

        LootTableView.Entry entry = LootTableView.entryOf(definition);

        assertEquals(LootTableView.Kind.TAG, entry.kind());
        assertEquals("minecraft:logs", entry.id());
        assertEquals(1, entry.weight(), "weight is at least 1");
        assertEquals(5, entry.countMin());
        assertEquals(5, entry.countMax(), "max is never below min");
    }
}
