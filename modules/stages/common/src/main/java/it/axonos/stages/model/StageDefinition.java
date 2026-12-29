package it.axonos.stages.model;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;
import it.axonos.core.config.AxonConfigManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;


public final class StageDefinition {

    public enum Mode {
        @SerializedName("all") ALL,
        @SerializedName("any") ANY
    }

    public static final class Locks {
        public List<String> recipes = new ArrayList<>();
        public List<String> items = new ArrayList<>();
        public List<String> blocks = new ArrayList<>();
        public List<String> dimensions = new ArrayList<>();

        public List<String> of(LockType type) {
            return switch (type) {
                case RECIPES -> recipes;
                case ITEMS -> items;
                case BLOCKS -> blocks;
                case DIMENSIONS -> dimensions;
            };
        }
    }

    public static final class Unlock {
        public Mode mode = Mode.ALL;
        public List<UnlockCondition> conditions = new ArrayList<>();
    }

    public static final int MAX_JSON_LENGTH = 200_000;
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]{1,64}");

    public String id = "";
    public String name = "";
    public String description = "";
    public String icon = "minecraft:book";
    public boolean global;
    public List<String> requires = new ArrayList<>();
    public Locks locks = new Locks();
    public Unlock unlock = new Unlock();

    public static boolean isValidId(String id) {
        return ID.matcher(id).matches() && !id.startsWith(".");
    }

    public static String slug(String name) {
        String slug = name.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        if (slug.length() > 48) {
            slug = slug.substring(0, 48);
        }
        return slug.isEmpty() ? "stage" : slug;
    }

    public String displayName() {
        return name.isBlank() ? id : name;
    }

    public static StageDefinition fromJson(JsonElement json) {
        StageDefinition stage = AxonConfigManager.GSON.fromJson(json, StageDefinition.class);
        if (stage == null) {
            throw new JsonParseException("empty stage");
        }
        stage.normalize();
        return stage;
    }

    public static StageDefinition fromJson(String json) {
        return fromJson(com.google.gson.JsonParser.parseString(json));
    }

    public JsonElement toJson() {
        return AxonConfigManager.GSON.toJsonTree(this);
    }

    public StageDefinition copy() {
        return fromJson(toJson());
    }

    private void normalize() {
        id = id == null ? "" : id.trim();
        name = name == null ? "" : name;
        description = description == null ? "" : description;
        icon = icon == null || icon.isBlank() ? "minecraft:book" : icon;
        requires = clean(requires);
        locks = locks == null ? new Locks() : locks;
        locks.recipes = clean(locks.recipes);
        locks.items = clean(locks.items);
        locks.blocks = clean(locks.blocks);
        locks.dimensions = clean(locks.dimensions);
        unlock = unlock == null ? new Unlock() : unlock;
        unlock.mode = unlock.mode == null ? Mode.ALL : unlock.mode;
        unlock.conditions = unlock.conditions == null ? new ArrayList<>() : new ArrayList<>(unlock.conditions);
        unlock.conditions.removeIf(condition -> condition == null || condition.type == null || condition.target == null
            || Selector.parse(condition.target) == null);
    }

    private static List<String> clean(List<String> values) {
        List<String> result = new ArrayList<>();
        if (values != null) {
            for (String value : values) {
                if (value != null && !value.isBlank() && !result.contains(value.trim())) {
                    result.add(value.trim());
                }
            }
        }
        return result;
    }
}
