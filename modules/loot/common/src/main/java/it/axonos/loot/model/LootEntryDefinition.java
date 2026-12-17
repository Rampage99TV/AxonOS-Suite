package it.axonos.loot.model;

import java.util.Locale;

 
public final class LootEntryDefinition {

    public static final String TYPE_ITEM = "item";
    public static final String TYPE_TAG = "tag";

     
    public String type = TYPE_ITEM;
     
    public String id = "minecraft:air";
    public int weight = 1;
    public int countMin = 1;
    public int countMax = 1;
     
    public float chance = 1.0F;
    public boolean killedByPlayerOnly = false;
     
    public float lootingBonus = 0.0F;

    public LootEntryDefinition() {
    }

    public static LootEntryDefinition item(String id, int weight, int countMin, int countMax) {
        LootEntryDefinition entry = new LootEntryDefinition();
        entry.id = id;
        entry.weight = weight;
        entry.countMin = countMin;
        entry.countMax = countMax;
        return entry;
    }

    public boolean isTag() {
        return type != null && TYPE_TAG.equals(type.toLowerCase(Locale.ROOT));
    }

     
    public String cleanId() {
        String value = id == null ? "" : id.trim();
        return value.startsWith("#") ? value.substring(1) : value;
    }

    public LootEntryDefinition copy() {
        LootEntryDefinition copy = new LootEntryDefinition();
        copy.type = type;
        copy.id = id;
        copy.weight = weight;
        copy.countMin = countMin;
        copy.countMax = countMax;
        copy.chance = chance;
        copy.killedByPlayerOnly = killedByPlayerOnly;
        copy.lootingBonus = lootingBonus;
        return copy;
    }
}
