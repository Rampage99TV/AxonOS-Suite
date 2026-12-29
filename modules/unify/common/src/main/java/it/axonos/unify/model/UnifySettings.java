package it.axonos.unify.model;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Map;
import java.util.TreeMap;


public final class UnifySettings {

    public final Map<String, String> choices = new TreeMap<>();
    public boolean hideInViewers = true;
    public boolean convertInventories;

    public UnifySettings copy() {
        UnifySettings copy = new UnifySettings();
        copy.choices.putAll(choices);
        copy.hideInViewers = hideInViewers;
        copy.convertInventories = convertInventories;
        return copy;
    }

    public boolean sameAs(UnifySettings other) {
        return choices.equals(other.choices) && hideInViewers == other.hideInViewers && convertInventories == other.convertInventories;
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("hideInViewers", hideInViewers);
        json.addProperty("convertInventories", convertInventories);
        JsonObject entries = new JsonObject();
        choices.forEach(entries::addProperty);
        json.add("choices", entries);
        return json;
    }

    public static UnifySettings fromJson(JsonElement element) {
        JsonObject json = element.getAsJsonObject();
        UnifySettings settings = new UnifySettings();
        if (json.has("hideInViewers")) {
            settings.hideInViewers = json.get("hideInViewers").getAsBoolean();
        }
        if (json.has("convertInventories")) {
            settings.convertInventories = json.get("convertInventories").getAsBoolean();
        }
        if (json.has("choices")) {
            json.getAsJsonObject("choices").entrySet().forEach(entry -> settings.choices.put(entry.getKey(), entry.getValue().getAsString()));
        }
        return settings;
    }
}
