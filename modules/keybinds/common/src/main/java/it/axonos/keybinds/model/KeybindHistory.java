package it.axonos.keybinds.model;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.axonos.core.config.AxonConfigManager;
import it.axonos.core.history.AxonHistory;
import it.axonos.core.history.HistoryChange;
import it.axonos.core.history.HistoryNote;
import it.axonos.core.history.LocalHistoryModule;
import it.axonos.keybinds.AxonKeybindsCommon;
import it.axonos.keybinds.platform.KeyNames;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;


public final class KeybindHistory implements LocalHistoryModule {

    private static final String DOCUMENT = "bindings";

    @Override
    public String id() {
        return AxonKeybindsCommon.MODULE_NAME;
    }

    @Override
    public Map<String, String> read() {
        return Map.of(DOCUMENT, text(KeybindSession.capture().stagedBindings(false)));
    }

    @Override
    public void write(String document, @Nullable String content) {
        if (content == null) {
            return;
        }
        KeybindSession session = KeybindSession.capture();
        for (Map.Entry<String, JsonElement> binding : JsonParser.parseString(content).getAsJsonObject().entrySet()) {
            session.entry(binding.getKey()).ifPresent(entry -> KeyNames.tryParse(binding.getValue().getAsString()).ifPresent(entry::stage));
        }
        session.apply();
    }

    @Override
    public Merging merging(String document) {
        return Merging.ALWAYS;
    }

    @Override
    public void apply() {
    }

    static void record(Map<String, String> before, Map<String, String> after, String label) {
        if (before.isEmpty()) {
            return;
        }
        HistoryNote note = before.size() == 1 ? HistoryNote.of(HistoryNote.Action.CHANGED, label, "")
            : HistoryNote.many(HistoryNote.Action.CHANGED, before.size(), "");
        AxonHistory.local().record(AxonKeybindsCommon.MODULE_NAME, "", note, List.of(new HistoryChange(DOCUMENT, text(before), text(after))));
    }

    private static String text(Map<String, String> bindings) {
        JsonObject json = new JsonObject();
        bindings.forEach(json::addProperty);
        return AxonConfigManager.GSON.toJson(json);
    }
}
