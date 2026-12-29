package it.axonos.loot.sim;

import it.axonos.loot.model.LootEditDefinition;
import it.axonos.loot.model.LootEditMode;
import it.axonos.loot.model.LootEntryDefinition;
import it.axonos.loot.model.LootPoolDefinition;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

 
public record LootTableView(String id, LootCategory category, List<Pool> pools) {

     
    public enum Kind {
        ITEM,
        TAG,
         
        EMPTY,
         
        TABLE,
         
        CUSTOM
    }

     
    public record Pool(String name, int rollsMin, int rollsMax, float bonusRolls, float chance, boolean killedByPlayerOnly,
                       boolean custom, boolean added, List<Entry> entries) {

        public int totalWeight() {
            int total = 0;
            for (Entry entry : entries) {
                total += Math.max(0, entry.weight());
            }
            return total;
        }
    }

     
    public record Entry(Kind kind, String id, int weight, int countMin, int countMax, float chance, boolean killedByPlayerOnly,
                        float lootingBonus, boolean custom) {

         
        public float percentOf(Pool pool) {
            int total = pool.totalWeight();
            return total <= 0 ? 0 : 100.0F * Math.max(0, weight) / total;
        }

         
        public String removalKey() {
            return kind == Kind.TAG ? "#" + id : id;
        }
    }

    public static Entry entryOf(LootEntryDefinition definition) {
        return new Entry(definition.isTag() ? Kind.TAG : Kind.ITEM, normalize(definition.cleanId()), Math.max(1, definition.weight),
            Math.max(0, definition.countMin), Math.max(definition.countMin, definition.countMax), definition.chance,
            definition.killedByPlayerOnly, definition.lootingBonus, false);
    }

    public static Pool poolOf(LootPoolDefinition definition) {
        List<Entry> entries = new ArrayList<>();
        for (LootEntryDefinition entry : definition.entries()) {
            entries.add(entryOf(entry));
        }
        return new Pool(definition.name == null ? "" : definition.name, Math.max(0, definition.rollsMin),
            Math.max(definition.rollsMin, definition.rollsMax), Math.max(0, definition.bonusRolls), 1.0F, false, false, true,
            List.copyOf(entries));
    }

     
    public LootTableView withEdit(LootEditDefinition edit) {
        List<Pool> result = new ArrayList<>();
        if (edit.mode() == LootEditMode.MODIFY) {
            Set<String> removed = new HashSet<>();
            for (String id : edit.removeItems()) {
                String value = id.trim();
                removed.add(value.startsWith("#") ? "#" + normalize(value.substring(1)) : normalize(value));
            }
            for (Pool pool : pools) {
                List<Entry> kept = pool.entries().stream().filter(entry -> !removed.contains(entry.removalKey())).toList();
                result.add(new Pool(pool.name(), pool.rollsMin(), pool.rollsMax(), pool.bonusRolls(), pool.chance(),
                    pool.killedByPlayerOnly(), pool.custom(), pool.added(), kept));
            }
        }
        for (LootPoolDefinition pool : edit.addPools()) {
            result.add(poolOf(pool));
        }
        return new LootTableView(id, category, List.copyOf(result));
    }

     
    public static String normalize(String id) {
        String value = id.trim().toLowerCase(Locale.ROOT);
        return value.isEmpty() || value.contains(":") ? value : "minecraft:" + value;
    }
}
