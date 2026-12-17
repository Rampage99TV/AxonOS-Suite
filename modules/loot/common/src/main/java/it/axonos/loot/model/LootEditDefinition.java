package it.axonos.loot.model;

import it.axonos.core.util.AxonRegistryHelper;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

 
public final class LootEditDefinition {

    public static final int SCHEMA_VERSION = 1;

    public int schemaVersion = SCHEMA_VERSION;
    public String targetTable = "";
    public LootEditMode mode = LootEditMode.MODIFY;
     
    public List<String> removeItems = new ArrayList<>();
     
    public List<LootPoolDefinition> addPools = new ArrayList<>();

    public LootEditDefinition() {
    }

    public static LootEditDefinition create(String targetTable, LootEditMode mode) {
        LootEditDefinition definition = new LootEditDefinition();
        definition.targetTable = targetTable;
        definition.mode = mode;
        return definition;
    }

    public LootEditMode mode() {
        return mode == null ? LootEditMode.MODIFY : mode;
    }

    public List<String> removeItems() {
        if (removeItems == null) {
            removeItems = new ArrayList<>();
        }
        return removeItems;
    }

    public List<LootPoolDefinition> addPools() {
        if (addPools == null) {
            addPools = new ArrayList<>();
        }
        return addPools;
    }

     
    public boolean isPurelyAdditive() {
        return mode() == LootEditMode.MODIFY && removeItems().isEmpty();
    }

     
    public List<String> validate() {
        List<String> problems = new ArrayList<>();
        if (AxonRegistryHelper.parseId(targetTable) == null) {
            problems.add("Invalid target table id '" + targetTable + "'");
        }
        for (String removed : removeItems()) {
            String id = removed.startsWith("#") ? removed.substring(1) : removed;
            if (AxonRegistryHelper.parseId(id) == null) {
                problems.add("Invalid removeItems id '" + removed + "'");
            }
        }
        for (int p = 0; p < addPools().size(); p++) {
            LootPoolDefinition pool = addPools().get(p);
            String where = "Pool " + (p + 1);
            if (pool.rollsMin < 0 || pool.rollsMax < pool.rollsMin) {
                problems.add(where + ": rolls must be 0 <= min <= max");
            }
            if (pool.bonusRolls < 0) {
                problems.add(where + ": bonus rolls must be >= 0");
            }
            if (pool.entries().isEmpty()) {
                problems.add(where + ": no entries");
            }
            for (LootEntryDefinition entry : pool.entries()) {
                String label = where + " / " + entry.id;
                Identifier id = AxonRegistryHelper.parseId(entry.cleanId());
                if (id == null) {
                    problems.add(label + ": invalid id");
                } else if (!entry.isTag() && AxonRegistryHelper.item(id).isEmpty()) {
                    problems.add(label + ": unknown item");
                }
                if (entry.weight < 1) {
                    problems.add(label + ": weight must be >= 1");
                }
                if (entry.countMin < 0 || entry.countMax < entry.countMin) {
                    problems.add(label + ": count must be 0 <= min <= max");
                }
                if (entry.chance < 0 || entry.chance > 1) {
                    problems.add(label + ": chance must be between 0 and 1");
                }
                if (entry.lootingBonus < 0) {
                    problems.add(label + ": looting bonus must be >= 0");
                }
            }
        }
        return problems;
    }

    public LootEditDefinition copy() {
        LootEditDefinition copy = create(targetTable, mode());
        copy.schemaVersion = schemaVersion;
        copy.removeItems.addAll(removeItems());
        for (LootPoolDefinition pool : addPools()) {
            copy.addPools.add(pool.copy());
        }
        return copy;
    }
}
