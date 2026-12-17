package it.axonos.recipes.data;

import org.jetbrains.annotations.Nullable;

 
public enum RecipeKind {
    SHAPED("crafting_shaped", 9, 0),
    SHAPELESS("crafting_shapeless", 9, 0),
    SMELTING("smelting", 1, 200),
    BLASTING("blasting", 1, 100),
    SMOKING("smoking", 1, 100),
     
    MODDED("modded", 0, 0);

    private final String serialName;
    private final int slots;
    private final int defaultCookingTime;

    RecipeKind(String serialName, int slots, int defaultCookingTime) {
        this.serialName = serialName;
        this.slots = slots;
        this.defaultCookingTime = defaultCookingTime;
    }

     
    public String serialName() {
        return serialName;
    }

     
    public String vanillaType() {
        return "minecraft:" + serialName;
    }

     
    public int slots() {
        return slots;
    }

    public boolean isCrafting() {
        return this == SHAPED || this == SHAPELESS;
    }

    public boolean isCooking() {
        return this == SMELTING || this == BLASTING || this == SMOKING;
    }

     
    public boolean isModded() {
        return this == MODDED;
    }

     
    public int defaultCookingTime() {
        return defaultCookingTime;
    }

     
    @Nullable
    public static RecipeKind bySerialName(@Nullable String name) {
        if (name == null) {
            return null;
        }
        String plain = name.startsWith("minecraft:") ? name.substring("minecraft:".length()) : name;
        for (RecipeKind kind : values()) {
            if (kind.serialName.equals(plain)) {
                return kind;
            }
        }
        return null;
    }
}
