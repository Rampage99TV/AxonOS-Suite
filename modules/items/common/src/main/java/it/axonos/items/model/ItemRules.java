package it.axonos.items.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;


public final class ItemRules {

    private static final String DISABLED = "disabled";
    private static final String DELETE_OWNED = "deleteOwned";

    private final Set<String> rules = new LinkedHashSet<>();
    private boolean deleteOwned;

    public static ItemRules fromJson(JsonElement json) {
        ItemRules result = new ItemRules();
        if (!json.isJsonObject()) {
            throw new IllegalArgumentException("expected a JSON object");
        }
        JsonObject object = json.getAsJsonObject();
        result.deleteOwned = object.has(DELETE_OWNED) && object.get(DELETE_OWNED).getAsBoolean();
        if (object.has(DISABLED)) {
            for (JsonElement entry : object.getAsJsonArray(DISABLED)) {
                ItemSelector selector = ItemSelector.parse(entry.getAsString());
                if (selector != null) {
                    result.rules.add(selector.toString());
                }
            }
        }
        return result;
    }

    public JsonObject toJson() {
        JsonObject object = new JsonObject();
        object.addProperty(DELETE_OWNED, deleteOwned);
        JsonArray list = new JsonArray();
        rules.forEach(list::add);
        object.add(DISABLED, list);
        return object;
    }

    public List<String> rules() {
        return List.copyOf(rules);
    }

    public boolean deleteOwned() {
        return deleteOwned;
    }

    public void setDeleteOwned(boolean deleteOwned) {
        this.deleteOwned = deleteOwned;
    }

    public Set<ResourceLocation> resolve(Collection<ResourceLocation> items, Function<ResourceLocation, Collection<ResourceLocation>> tags) {
        Set<ResourceLocation> result = new HashSet<>();
        for (int pass = 0; pass < 2; pass++) {
            for (String rule : rules) {
                ItemSelector selector = ItemSelector.parse(rule);
                if (selector != null && selector.negated() == (pass == 1)) {
                    List<ResourceLocation> matched = selector.select(items, tags).toList();
                    if (pass == 0) {
                        result.addAll(matched);
                    } else {
                        matched.forEach(result::remove);
                    }
                }
            }
        }
        return result;
    }

    public boolean remove(String rule) {
        return rules.remove(rule);
    }

    public void disable(ItemSelector target, Collection<ResourceLocation> items, Function<ResourceLocation, Collection<ResourceLocation>> tags) {
        rules.remove(target.negative().toString());
        if (!resolve(items, tags).containsAll(target.select(items, tags).toList())) {
            rules.add(target.positive().toString());
        }
    }

    public void enable(ItemSelector target, Collection<ResourceLocation> items, Function<ResourceLocation, Collection<ResourceLocation>> tags) {
        rules.remove(target.positive().toString());
        List<ResourceLocation> members = target.select(items, tags).toList();
        members.forEach(member -> rules.remove(member.toString()));
        Set<ResourceLocation> left = resolve(items, tags);
        if (members.stream().anyMatch(left::contains)) {
            rules.add(target.negative().toString());
        }
    }
}
