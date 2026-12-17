package it.axonos.recipes.schema;

import org.jetbrains.annotations.Nullable;

 
public final class SlotSpec {

     
    public enum Role { INGREDIENT, RESULT }

     
    public enum ResultStyle {
         
        STACK,
         
        NESTED
    }

    final String key;
    final String label;
    final Role role;
    final boolean list;
    int max = 1;
    boolean required = true;
    @Nullable
    String countKey;
    boolean countAlways;
    boolean chance;
    boolean fluids;
    ResultStyle resultStyle = ResultStyle.STACK;

    private SlotSpec(String key, String label, Role role, boolean list) {
        this.key = key;
        this.label = label;
        this.role = role;
        this.list = list;
    }

     
    public static SlotSpec ingredients(String key, String label, int max) {
        SlotSpec spec = new SlotSpec(key, label, Role.INGREDIENT, true);
        spec.max = max;
        return spec;
    }

     
    public static SlotSpec ingredient(String key, String label) {
        return new SlotSpec(key, label, Role.INGREDIENT, false);
    }

     
    public static SlotSpec results(String key, String label, int max) {
        SlotSpec spec = new SlotSpec(key, label, Role.RESULT, true);
        spec.max = max;
        spec.countKey = "count";
        return spec;
    }

     
    public static SlotSpec result(String key, String label) {
        return new SlotSpec(key, label, Role.RESULT, false).counted("count", false);
    }

     
    public SlotSpec counted(String key, boolean always) {
        this.countKey = key;
        this.countAlways = always;
        return this;
    }

     
    public SlotSpec chance() {
        this.chance = true;
        return this;
    }

     
    public SlotSpec fluids() {
        this.fluids = true;
        return this;
    }

    public SlotSpec optional() {
        this.required = false;
        return this;
    }

    public SlotSpec style(ResultStyle style) {
        this.resultStyle = style;
        return this;
    }

    public String key() {
        return key;
    }

    public String label() {
        return label;
    }

    public Role role() {
        return role;
    }

    public boolean isList() {
        return list;
    }

    public int max() {
        return max;
    }

    public boolean required() {
        return required;
    }

    public boolean hasCount() {
        return countKey != null;
    }

    public boolean hasChance() {
        return chance;
    }

    public boolean allowsFluids() {
        return fluids;
    }

     
    public boolean allowsTags() {
        return role == Role.INGREDIENT;
    }
}
