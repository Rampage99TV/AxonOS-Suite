package it.axonos.loot.sim;

import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

 
public final class LootSimulator {

    public static final int SMALL = 100;
    public static final int LARGE = 1000;

    private LootSimulator() {
    }

    public static List<SimulatedDropResult> simulate(LootTableView table, int iterations, RandomSource rng) {
        int runs = Math.max(1, iterations);
        Map<String, long[]> totals = new HashMap<>();  
        Set<String> droppedThisRun = new HashSet<>();
        List<LootTableView.Entry> candidates = new ArrayList<>();
        for (int run = 0; run < runs; run++) {
            droppedThisRun.clear();
            for (LootTableView.Pool pool : table.pools()) {
                if (pool.chance() < 1.0F && rng.nextFloat() >= pool.chance()) {
                    continue;
                }
                int rolls = between(rng, pool.rollsMin(), pool.rollsMax());
                for (int roll = 0; roll < rolls; roll++) {
                    candidates.clear();
                    int totalWeight = 0;
                    for (LootTableView.Entry entry : pool.entries()) {
                        if (entry.chance() < 1.0F && rng.nextFloat() >= entry.chance()) {
                            continue;
                        }
                        if (entry.weight() > 0) {
                            candidates.add(entry);
                            totalWeight += entry.weight();
                        }
                    }
                    if (totalWeight <= 0) {
                        continue;
                    }
                    int pick = rng.nextInt(totalWeight);
                    for (LootTableView.Entry entry : candidates) {
                        pick -= entry.weight();
                        if (pick < 0) {
                            drop(entry, rng, totals, droppedThisRun);
                            break;
                        }
                    }
                }
            }
        }
        List<SimulatedDropResult> results = new ArrayList<>();
        for (Map.Entry<String, long[]> row : totals.entrySet()) {
            long total = row.getValue()[0];
            long hits = row.getValue()[1];
            results.add(new SimulatedDropResult(row.getKey(), total, (double) total / runs, 100.0 * hits / runs));
        }
        results.sort(Comparator.comparingLong(SimulatedDropResult::total).reversed().thenComparing(SimulatedDropResult::id));
        return results;
    }

    private static void drop(LootTableView.Entry entry, RandomSource rng, Map<String, long[]> totals, Set<String> droppedThisRun) {
        String key = switch (entry.kind()) {
            case ITEM -> entry.id();
            case TAG -> "#" + entry.id();
            default -> null;
        };
        if (key == null) {
            return;
        }
        int count = between(rng, entry.countMin(), entry.countMax());
        if (count <= 0) {
            return;
        }
        long[] row = totals.computeIfAbsent(key, k -> new long[2]);
        row[0] += count;
        if (droppedThisRun.add(key)) {
            row[1]++;
        }
    }

    private static int between(RandomSource rng, int min, int max) {
        return max <= min ? Math.max(0, min) : min + rng.nextInt(max - min + 1);
    }
}
