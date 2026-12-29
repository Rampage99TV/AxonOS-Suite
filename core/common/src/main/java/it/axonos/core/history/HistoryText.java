package it.axonos.core.history;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.axonos.core.AxonCoreCommon;
import it.axonos.core.util.AxonRegistryHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;


public final class HistoryText {

    private static final String PREFIX = AxonCoreCommon.MOD_ID + ".history.";
    private static final JsonObject ENGLISH = loadEnglish();

    private HistoryText() {
    }

    private static JsonObject loadEnglish() {
        try (InputStream stream = HistoryText.class.getResourceAsStream("/assets/" + AxonCoreCommon.MOD_ID + "/lang/en_us.json")) {
            if (stream != null) {
                try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                    return JsonParser.parseReader(reader).getAsJsonObject();
                }
            }
        } catch (IOException | RuntimeException e) {
            AxonCoreCommon.LOGGER.warn("Cannot read the English texts of the history", e);
        }
        return new JsonObject();
    }

    public static MutableComponent of(String key, Object... args) {
        String full = PREFIX + key;
        return Component.translatableWithFallback(full, ENGLISH.has(full) ? ENGLISH.get(full).getAsString() : full, args);
    }

    public static String module(String id) {
        return "AxonOS " + moduleName(id);
    }

    public static String moduleName(String id) {
        return id.isEmpty() ? id : Character.toUpperCase(id.charAt(0)) + id.substring(1);
    }

    public static Component title(String module, HistoryNote note) {
        String action = "action." + note.action().name().toLowerCase(Locale.ROOT);
        if (note.action() == HistoryNote.Action.OPTIONS) {
            return of(action);
        }
        return of(action, note.count() == 1 || !note.subject().isEmpty() ? subject(module, note) : of("many." + module, note.count()));
    }

    private static Component subject(String module, HistoryNote note) {
        if (module.equals("items") && note.subject().equals(note.icon())) {
            return AxonRegistryHelper.item(note.subject()).<Component>map(item -> new ItemStack(item).getHoverName())
                .orElseGet(() -> Component.literal(note.subject()));
        }
        return Component.literal(note.subject());
    }
}
