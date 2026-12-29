package it.axonos.core.history;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;


public record HistoryEntry(long id, long time, String module, String author, HistoryNote note, List<HistoryChange> changes, long undoneAt) {

    public boolean undone() {
        return undoneAt > 0;
    }

    public HistoryEntry withUndoneAt(long moment) {
        return new HistoryEntry(id, time, module, author, note, changes, moment);
    }

    public boolean touches(String document) {
        return changes.stream().anyMatch(change -> change.document().equals(document));
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("id", id);
        json.addProperty("time", time);
        json.addProperty("module", module);
        json.addProperty("author", author);
        json.addProperty("action", note.action().name());
        json.addProperty("subject", note.subject());
        json.addProperty("icon", note.icon());
        json.addProperty("count", note.count());
        json.addProperty("undoneAt", undoneAt);
        JsonArray list = new JsonArray();
        for (HistoryChange change : changes) {
            JsonObject element = new JsonObject();
            element.addProperty("document", change.document());
            if (change.before() != null) {
                element.addProperty("before", change.before());
            }
            if (change.after() != null) {
                element.addProperty("after", change.after());
            }
            list.add(element);
        }
        json.add("changes", list);
        return json;
    }

    public static HistoryEntry fromJson(JsonElement element) {
        JsonObject json = element.getAsJsonObject();
        List<HistoryChange> changes = new ArrayList<>();
        for (JsonElement item : json.getAsJsonArray("changes")) {
            JsonObject change = item.getAsJsonObject();
            changes.add(new HistoryChange(change.get("document").getAsString(), text(change, "before"), text(change, "after")));
        }
        HistoryNote note = new HistoryNote(HistoryNote.Action.valueOf(json.get("action").getAsString()), json.get("subject").getAsString(),
            json.get("icon").getAsString(), json.get("count").getAsInt());
        return new HistoryEntry(json.get("id").getAsLong(), json.get("time").getAsLong(), json.get("module").getAsString(),
            json.get("author").getAsString(), note, List.copyOf(changes), json.get("undoneAt").getAsLong());
    }

    @Nullable
    private static String text(JsonObject json, String key) {
        return json.has(key) ? json.get(key).getAsString() : null;
    }
}
