package it.axonos.loot.sim;

import net.minecraft.resources.Identifier;

 
public enum LootCategory {
    CHESTS,
    ENTITIES,
    BLOCKS,
    OTHER;

    public static LootCategory of(Identifier table) {
        String path = table.getPath();
        if (path.startsWith("chests/")) {
            return CHESTS;
        }
        if (path.startsWith("entities/")) {
            return ENTITIES;
        }
        if (path.startsWith("blocks/")) {
            return BLOCKS;
        }
        return OTHER;
    }
}
