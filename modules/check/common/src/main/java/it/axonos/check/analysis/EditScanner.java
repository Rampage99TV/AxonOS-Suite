package it.axonos.check.analysis;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;


public final class EditScanner {

    public static final String RECIPES = "recipes";
    public static final String LOOT = "loot";
    public static final String STAGES = "stages";
    public static final String ITEMS = "items";
    public static final String UNIFY = "unify";

    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final Set<String> REGISTERED_KEYS = Set.of("item", "id", "fluid", "chemical", "gas", "block");

    private final PackContent content;
    private final List<Finding> findings = new ArrayList<>();

    public EditScanner(PackContent content) {
        this.content = content;
    }

    public List<Finding> findings() {
        return findings;
    }

    private static String full(String id) {
        String text = id.trim();
        return text.contains(":") ? text : "minecraft:" + text;
    }

    private final class Missing {
        private final Set<String> ids = new LinkedHashSet<>();
        private boolean mod;

        private void check(String raw, Predicate<String> exists) {
            boolean tag = raw.startsWith("#");
            String id = full(tag ? raw.substring(1) : raw);
            if (!exists.test(id)) {
                ids.add((tag ? "#" : "") + id);
                mod |= !content.hasNamespace(Finding.namespace(id));
            }
        }

        private void ingredient(String raw) {
            if (!raw.isBlank()) {
                check(raw, raw.startsWith("#") ? content::hasItemTag : content::hasItem);
            }
        }

        private void mod(String namespace) {
            if (!content.hasNamespace(namespace)) {
                ids.add("@" + namespace);
                mod = true;
            }
        }

        private boolean report(String module, String target, String name) {
            if (ids.isEmpty()) {
                return false;
            }
            findings.add(Finding.brokenEdit(module, target, name, mod ? Finding.Reason.MISSING_MOD : Finding.Reason.MISSING_CONTENT,
                List.copyOf(ids)));
            return true;
        }
    }

    public void customRecipe(JsonObject json, boolean disabled) {
        String id = text(json, "id");
        Missing missing = new Missing();
        if (json.get("recipe") instanceof JsonObject recipe) {
            String type = text(recipe, "type");
            if (!type.isEmpty()) {
                missing.check(type, content::hasRecipeSerializer);
            }
            references(recipe, "", missing);
        } else {
            strings(json.get("grid"), missing::ingredient);
            strings(json.get("ingredients"), missing::ingredient);
            strings(json.get("ingredient"), missing::ingredient);
            strings(json.get("result"), missing::ingredient);
        }
        if (!missing.report(RECIPES, id, id) && !disabled && !content.isRecipeLoaded(id)) {
            findings.add(Finding.brokenEdit(RECIPES, id, id, Finding.Reason.NOT_LOADED, List.of()));
        }
    }

    private void references(JsonElement json, String key, Missing missing) {
        if (json instanceof JsonObject object) {
            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                if (!entry.getKey().equals("components") && !entry.getKey().endsWith("conditions")) {
                    references(entry.getValue(), entry.getKey(), missing);
                }
            }
        } else if (json instanceof JsonArray array) {
            array.forEach(element -> references(element, key, missing));
        } else if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            String value = json.getAsString();
            boolean tag = value.startsWith("#");
            String id = tag ? value.substring(1) : value;
            if (!ID.matcher(id).matches()) {
                return;
            }
            if (tag || key.equals("tag")) {
                missing.check("#" + id, content::hasAnyTag);
            } else if (REGISTERED_KEYS.contains(key) || !content.hasNamespace(Finding.namespace(id))) {
                missing.check(id, content::hasRegistered);
            }
        }
    }

    public void disabledRecipes(JsonElement json) {
        strings(json, id -> {
            Missing missing = new Missing();
            missing.check(id, content::hasRecipe);
            missing.report(RECIPES, full(id), full(id));
        });
    }

    public void lootEdit(JsonObject json) {
        String table = full(text(json, "targetTable"));
        Missing missing = new Missing();
        missing.check(table, content::hasLootTable);
        strings(json.get("removeItems"), missing::ingredient);
        for (JsonElement pool : array(json.get("addPools"))) {
            for (JsonElement element : pool instanceof JsonObject object ? array(object.get("entries")) : new JsonArray()) {
                if (element instanceof JsonObject entry) {
                    String id = text(entry, "id");
                    boolean tag = text(entry, "type").equalsIgnoreCase("tag");
                    missing.ingredient(tag && !id.startsWith("#") ? "#" + id : id);
                }
            }
        }
        missing.report(LOOT, table, table);
    }

    public void disabledLoot(JsonElement json) {
        strings(json, id -> {
            Missing missing = new Missing();
            missing.check(id, content::hasLootTable);
            missing.report(LOOT, full(id), full(id));
        });
    }

    public void stage(String id, JsonObject json, Set<String> stages) {
        Missing missing = new Missing();
        if (json.get("locks") instanceof JsonObject locks) {
            strings(locks.get("recipes"), raw -> stageRecipe(raw, missing));
            strings(locks.get("items"), raw -> selector(raw, missing, content::hasItem, content::hasItemTag));
            strings(locks.get("blocks"), raw -> selector(raw, missing, content::hasBlock, content::hasBlockTag));
            strings(locks.get("dimensions"), raw -> selector(raw, missing, content::hasDimension, tag -> true));
        }
        if (!text(json, "icon").isEmpty()) {
            missing.ingredient(text(json, "icon"));
        }
        strings(json.get("requires"), other -> {
            if (!stages.contains(other)) {
                missing.ids.add(other);
            }
        });
        if (json.get("unlock") instanceof JsonObject unlock) {
            for (JsonElement element : array(unlock.get("conditions"))) {
                if (element instanceof JsonObject condition) {
                    condition(text(condition, "type"), text(condition, "target"), missing);
                }
            }
        }
        String name = text(json, "name");
        missing.report(STAGES, id, name.isBlank() ? id : name);
    }

    private void stageRecipe(String raw, Missing missing) {
        String text = raw.startsWith("!") ? raw.substring(1).trim() : raw.trim();
        if (text.startsWith("output:") && text.indexOf(':', 7) > 0) {
            missing.check(text.substring(7), content::hasItem);
        } else if (text.startsWith("type:") && text.indexOf(':', 5) > 0) {
            missing.check(text.substring(5), content::hasRecipeType);
        } else {
            selector(text, missing, this::hasRecipeOrParent, content::hasItemTag);
        }
    }

    private boolean hasRecipeOrParent(String id) {
        for (String known = id; known.indexOf(':') > 0; known = known.substring(0, known.lastIndexOf('/'))) {
            if (content.hasRecipe(known)) {
                return true;
            }
            if (known.lastIndexOf('/') < 0) {
                return false;
            }
        }
        return false;
    }

    private void condition(String type, String target, Missing missing) {
        switch (type) {
            case "advancement" -> missing.check(target, content::hasAdvancement);
            case "item", "craft" -> selector(target, missing, content::hasItem, content::hasItemTag);
            case "kill" -> selector(target, missing, content::hasEntity, content::hasEntityTag);
            case "dimension" -> missing.check(target, content::hasDimension);
            default -> {
            }
        }
    }

    private void selector(String raw, Missing missing, Predicate<String> exists, Predicate<String> tagExists) {
        String text = raw.startsWith("!") ? raw.substring(1).trim() : raw.trim();
        if (text.startsWith("@")) {
            missing.mod(text.substring(1));
        } else if (!text.isEmpty()) {
            missing.check(text, text.startsWith("#") ? tagExists : exists);
        }
    }

    public void disabledItems(JsonElement json) {
        if (json instanceof JsonObject object) {
            strings(object.get("disabled"), raw -> {
                Missing missing = new Missing();
                selector(raw, missing, content::hasItem, content::hasItemTag);
                String target = raw.startsWith("!") ? raw.substring(1) : raw;
                missing.report(ITEMS, target, raw);
            });
        }
    }

    public void unify(JsonElement json) {
        if (json instanceof JsonObject object && object.get("choices") instanceof JsonObject choices) {
            for (Map.Entry<String, JsonElement> choice : choices.entrySet()) {
                String tag = full(choice.getKey().startsWith("#") ? choice.getKey().substring(1) : choice.getKey());
                Missing missing = new Missing();
                missing.check("#" + tag, content::hasItemTag);
                strings(choice.getValue(), item -> missing.check(item, content::hasItem));
                if (missing.ids.isEmpty()) {
                    strings(choice.getValue(), item -> missing.check(item, id -> content.isItemInTag(id, tag)));
                }
                missing.report(UNIFY, tag, "#" + tag);
            }
        }
    }

    private static String text(JsonObject json, String key) {
        JsonElement value = json.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString().trim() : "";
    }

    private static JsonArray array(JsonElement json) {
        return json instanceof JsonArray array ? array : new JsonArray();
    }

    private static void strings(JsonElement json, java.util.function.Consumer<String> action) {
        if (json instanceof JsonArray array) {
            array.forEach(element -> strings(element, action));
        } else if (json != null && json.isJsonPrimitive() && !json.getAsString().isBlank()) {
            action.accept(json.getAsString().trim());
        }
    }
}
