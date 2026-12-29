package it.axonos.loot.model;

import java.util.ArrayList;
import java.util.List;

 
public final class LootPoolDefinition {

     
    public String name = "";
    public int rollsMin = 1;
    public int rollsMax = 1;
    public float bonusRolls = 0.0F;
    public List<LootEntryDefinition> entries = new ArrayList<>();

    public LootPoolDefinition() {
    }

    public List<LootEntryDefinition> entries() {
        if (entries == null) {
            entries = new ArrayList<>();
        }
        return entries;
    }

     
    public int totalWeight() {
        int total = 0;
        for (LootEntryDefinition entry : entries()) {
            total += Math.max(0, entry.weight);
        }
        return total;
    }

    public LootPoolDefinition copy() {
        LootPoolDefinition copy = new LootPoolDefinition();
        copy.name = name;
        copy.rollsMin = rollsMin;
        copy.rollsMax = rollsMax;
        copy.bonusRolls = bonusRolls;
        for (LootEntryDefinition entry : entries()) {
            copy.entries.add(entry.copy());
        }
        return copy;
    }
}
