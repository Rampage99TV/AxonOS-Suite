package it.axonos.check.analysis;


public interface PackContent {

    boolean hasNamespace(String namespace);

    boolean hasItem(String id);

    boolean hasItemTag(String id);

    boolean hasBlock(String id);

    boolean hasBlockTag(String id);

    boolean hasRegistered(String id);

    boolean hasAnyTag(String id);

    boolean isItemInTag(String item, String tag);

    boolean hasRecipe(String id);

    boolean isRecipeLoaded(String id);

    boolean hasRecipeType(String id);

    boolean hasRecipeSerializer(String id);

    boolean hasLootTable(String id);

    boolean hasDimension(String id);

    boolean hasAdvancement(String id);

    boolean hasEntity(String id);

    boolean hasEntityTag(String id);
}
