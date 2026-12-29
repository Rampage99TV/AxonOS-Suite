package it.axonos.keybinds.external;

import it.axonos.keybinds.AxonKeybindsCommon;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ExternalKeybinds {

    private static final List<ExternalKeybindSource> SOURCES = new CopyOnWriteArrayList<>();

    private ExternalKeybinds() {
    }

    public static void register(ExternalKeybindSource source) {
        SOURCES.add(source);
        AxonKeybindsCommon.LOGGER.info("External hotkeys: added {}", source.modName());
    }

    public static Map<ExternalKeybindSource, List<ExternalKeybind>> snapshot() {
        Map<ExternalKeybindSource, List<ExternalKeybind>> out = new LinkedHashMap<>();
        for (ExternalKeybindSource source : SOURCES) {
            try {
                out.put(source, List.copyOf(source.keybinds()));
            } catch (RuntimeException | LinkageError e) {
                disable(source, e);
            }
        }
        return out;
    }

    public static Map<String, ExternalKeybind> byId() {
        Map<String, ExternalKeybind> out = new LinkedHashMap<>();
        snapshot().values().forEach(list -> list.forEach(bind -> out.putIfAbsent(bind.id(), bind)));
        return out;
    }

    public static void saveAll() {
        for (ExternalKeybindSource source : new ArrayList<>(SOURCES)) {
            save(source);
        }
    }

    public static void save(ExternalKeybindSource source) {
        try {
            source.save();
        } catch (RuntimeException | LinkageError e) {
            disable(source, e);
        }
    }

    private static void disable(ExternalKeybindSource source, Throwable e) {
        SOURCES.remove(source);
        AxonKeybindsCommon.LOGGER.warn("External hotkeys of {} disabled: the mod's key system changed", source.modName(), e);
    }
}
