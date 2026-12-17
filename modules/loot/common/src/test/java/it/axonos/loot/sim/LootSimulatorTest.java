package it.axonos.loot.sim;

import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LootSimulatorTest {

    private static LootTableView.Entry item(String id, int weight, int min, int max) {
        return new LootTableView.Entry(LootTableView.Kind.ITEM, id, weight, min, max, 1.0F, false, 0.0F, false);
    }

    private static LootTableView.Pool pool(int rollsMin, int rollsMax, float chance, LootTableView.Entry... entries) {
        return new LootTableView.Pool("", rollsMin, rollsMax, 0.0F, chance, false, false, false, List.of(entries));
    }

    private static LootTableView table(LootTableView.Pool... pools) {
        return new LootTableView("minecraft:chests/test", LootCategory.CHESTS, List.of(pools));
    }

    @Test
    void singleEntryAlwaysDropsWithinItsCountRange() {
        LootTableView table = table(pool(1, 1, 1.0F, item("minecraft:diamond", 1, 2, 4)));

        List<SimulatedDropResult> results = LootSimulator.simulate(table, LootSimulator.LARGE, RandomSource.create(1L));

        assertEquals(1, results.size());
        SimulatedDropResult diamond = results.get(0);
        assertEquals("minecraft:diamond", diamond.id());
        assertEquals(100.0, diamond.hitPercent(), 1e-9);
        assertTrue(diamond.averagePer() >= 2.0 && diamond.averagePer() <= 4.0, "average " + diamond.averagePer());
        assertTrue(diamond.total() >= 2L * LootSimulator.LARGE && diamond.total() <= 4L * LootSimulator.LARGE);
    }

    @Test
    void weightsSplitTheRollsRoughlyInProportion() {
        LootTableView table = table(pool(1, 1, 1.0F, item("minecraft:stone", 3, 1, 1), item("minecraft:dirt", 1, 1, 1)));

        List<SimulatedDropResult> results = LootSimulator.simulate(table, 4000, RandomSource.create(7L));

        double stone = results.stream().filter(r -> r.id().equals("minecraft:stone")).findFirst().orElseThrow().hitPercent();
        double dirt = results.stream().filter(r -> r.id().equals("minecraft:dirt")).findFirst().orElseThrow().hitPercent();
        assertEquals(100.0, stone + dirt, 1e-9, "exactly one entry per roll");
        assertEquals(75.0, stone, 5.0);
        assertEquals(25.0, dirt, 5.0);
        assertEquals("minecraft:stone", results.get(0).id(), "sorted by total, largest first");
    }

    @Test
    void poolWithZeroChanceNeverRolls() {
        LootTableView table = table(pool(1, 1, 0.0F, item("minecraft:emerald", 1, 1, 1)));

        assertTrue(LootSimulator.simulate(table, LootSimulator.SMALL, RandomSource.create(3L)).isEmpty());
    }

    @Test
    void emptyAndNestedTableEntriesTakeWeightButDropNothing() {
        LootTableView.Entry empty = new LootTableView.Entry(LootTableView.Kind.EMPTY, "minecraft:empty", 1, 1, 1, 1.0F,
            false, 0.0F, false);
        LootTableView.Entry nested = new LootTableView.Entry(LootTableView.Kind.TABLE, "minecraft:chests/other", 1, 1, 1,
            1.0F, false, 0.0F, false);
        LootTableView table = table(pool(1, 1, 1.0F, empty, nested, item("minecraft:apple", 2, 1, 1)));

        List<SimulatedDropResult> results = LootSimulator.simulate(table, 4000, RandomSource.create(11L));

        assertEquals(1, results.size());
        assertEquals(50.0, results.get(0).hitPercent(), 5.0);
    }

    @Test
    void tagEntriesAreReportedWithAHash() {
        LootTableView.Entry planks = new LootTableView.Entry(LootTableView.Kind.TAG, "minecraft:planks", 1, 1, 1, 1.0F,
            false, 0.0F, false);

        List<SimulatedDropResult> results = LootSimulator.simulate(table(pool(1, 1, 1.0F, planks)), 10, RandomSource.create(5L));

        assertEquals("#minecraft:planks", results.get(0).id());
    }

    @Test
    void zeroRollsDropNothingAndIterationsBelowOneCountAsOne() {
        LootTableView none = table(pool(0, 0, 1.0F, item("minecraft:gold_ingot", 1, 1, 1)));
        assertTrue(LootSimulator.simulate(none, 50, RandomSource.create(9L)).isEmpty());

        LootTableView one = table(pool(1, 1, 1.0F, item("minecraft:gold_ingot", 1, 1, 1)));
        SimulatedDropResult result = LootSimulator.simulate(one, 0, RandomSource.create(9L)).get(0);
        assertEquals(1L, result.total());
        assertEquals(100.0, result.hitPercent(), 1e-9);
    }
}
