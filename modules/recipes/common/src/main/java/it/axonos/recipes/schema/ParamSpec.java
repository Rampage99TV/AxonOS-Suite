package it.axonos.recipes.schema;

import java.util.List;

 
public record ParamSpec(Type type, String key, String label, String defaultValue, double min, double max, List<String> values) {

     
    public enum Type {
        INT,
        FLOAT,
        BOOL,
        ENUM,
         
        CHEMICAL
    }

    public static ParamSpec intParam(String key, String label, int defaultValue, int min, int max) {
        return new ParamSpec(Type.INT, key, label, String.valueOf(defaultValue), min, max, List.of());
    }

    public static ParamSpec floatParam(String key, String label, float defaultValue, float min, float max) {
        return new ParamSpec(Type.FLOAT, key, label, String.valueOf(defaultValue), min, max, List.of());
    }

    public static ParamSpec boolParam(String key, String label, boolean defaultValue) {
        return new ParamSpec(Type.BOOL, key, label, String.valueOf(defaultValue), 0, 1, List.of());
    }

    public static ParamSpec enumParam(String key, String label, String... values) {
        return new ParamSpec(Type.ENUM, key, label, values[0], 0, 0, List.of(values));
    }

    public static ParamSpec chemical(String key, String label) {
        return new ParamSpec(Type.CHEMICAL, key, label, "", 1, Integer.MAX_VALUE, List.of());
    }
}
