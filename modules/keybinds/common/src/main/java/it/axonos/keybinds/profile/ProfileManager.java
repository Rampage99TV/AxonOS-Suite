package it.axonos.keybinds.profile;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.mojang.blaze3d.platform.InputConstants;
import it.axonos.core.config.AxonConfigManager;
import it.axonos.keybinds.AxonKeybindsCommon;
import it.axonos.keybinds.external.ExternalKeybind;
import it.axonos.keybinds.external.ExternalKeybinds;
import it.axonos.keybinds.platform.IKeybindPlatformHelper;
import it.axonos.keybinds.platform.KeyNames;
import it.axonos.keybinds.platform.KeybindServices;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public final class ProfileManager {

    public static final String DEFAULTS_FILE = "defaults.json";
    public static final String STATE_FILE = ".applied_state.json";
    public static final String PRESETS_DIR = "presets";

    private static @Nullable ProfileManager instance;

    private final Path dir;

    public ProfileManager(Path dir) {
        this.dir = dir;
    }

    public static ProfileManager get() {
        if (instance == null) {
            instance = new ProfileManager(AxonConfigManager.moduleDir(AxonKeybindsCommon.MODULE_NAME));
        }
        return instance;
    }

    public Path dir() {
        return dir;
    }

    public Path defaultsFile() {
        return dir.resolve(DEFAULTS_FILE);
    }

    public Path stateFile() {
        return dir.resolve(STATE_FILE);
    }

    public Path presetsDir() {
        return dir.resolve(PRESETS_DIR);
    }

    public Optional<KeybindProfile> readDefaults() {
        return readProfile(defaultsFile());
    }

    public Optional<AppliedState> readAppliedState() {
        return read(stateFile(), AppliedState.class);
    }

    private static Optional<KeybindProfile> readProfile(Path file) {
        return read(file, KeybindProfile.class);
    }

    private static <T> Optional<T> read(Path file, Class<T> type) {
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }
        Optional<JsonElement> json = AxonConfigManager.readJson(file);
        if (json.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(AxonConfigManager.GSON.fromJson(json.get(), type));
        } catch (JsonParseException e) {
            AxonKeybindsCommon.LOGGER.warn("Ignoring malformed keybind file {}: {}", file, e.getMessage());
            return Optional.empty();
        }
    }

    private static void write(Path file, Object value) throws IOException {
        AxonConfigManager.writeJson(file, AxonConfigManager.GSON.toJsonTree(value));
    }

    public boolean applyDefaultsIfNeeded() {
        Optional<KeybindProfile> defaults = readDefaults();
        AppliedState state = readAppliedState().orElse(null);
        if (!ProfileLock.shouldApply(defaults.orElse(null), state)) {
            return false;
        }
        KeybindProfile profile = defaults.get();
        Options options = Minecraft.getInstance().options;
        IKeybindPlatformHelper platform = KeybindServices.PLATFORM;
        Map<String, KeyMapping> byId = new HashMap<>();
        for (KeyMapping mapping : options.keyMappings) {
            byId.put(mapping.getName(), mapping);
        }

        Map<String, ExternalKeybind> externalById = ExternalKeybinds.byId();

        int applied = 0;
        boolean externalApplied = false;
        for (Map.Entry<String, String> binding : profile.bindings().entrySet()) {
            KeyMapping mapping = byId.get(binding.getKey());
            ExternalKeybind external = externalById.get(binding.getKey());
            Optional<InputConstants.Key> key = KeyNames.tryParse(binding.getValue());
            if (external != null && mapping == null && key.isPresent()) {
                try {
                    external.setKey(key.get());
                    externalApplied = true;
                    applied++;
                } catch (RuntimeException | LinkageError e) {
                    AxonKeybindsCommon.LOGGER.warn("Could not apply default binding {} = {}", binding.getKey(),
                        binding.getValue(), e);
                }
                continue;
            }
            if (mapping == null || key.isEmpty()) {

                AxonKeybindsCommon.LOGGER.debug("Skipping default binding {} = {}", binding.getKey(), binding.getValue());
                continue;
            }
            platform.applyKey(mapping, key.get());
            applied++;
        }
        KeyMapping.resetMapping();
        options.save();
        if (externalApplied) {
            ExternalKeybinds.saveAll();
        }

        try {
            write(stateFile(), new AppliedState(profile.version(), String.valueOf(profile.profileName),
                sha256(defaultsFile()), Instant.now().toString()));
        } catch (IOException e) {
            AxonKeybindsCommon.LOGGER.error("Could not write {}", stateFile(), e);
        }
        AxonKeybindsCommon.LOGGER.info("Applied modpack keybind defaults '{}' v{}: {} of {} bindings",
            profile.profileName, profile.version(), applied, profile.bindings().size());
        return true;
    }

    public Path exportCurrentAsDefault(boolean onlyModified) throws IOException {
        return exportDefaults(liveBindings(onlyModified));
    }

    public Path exportDefaults(Map<String, String> bindings) throws IOException {
        KeybindProfile existing = readDefaults().orElseGet(KeybindProfile::new);
        KeybindProfile profile = new KeybindProfile(
            existing.profileName == null ? "Modpack Default" : existing.profileName,
            existing.version().isEmpty() ? "1.0.0" : existing.version(),
            existing.reapplyOnVersionBump,
            bindings);
        write(defaultsFile(), profile);
        write(stateFile(), new AppliedState(profile.version(), profile.profileName, sha256(defaultsFile()),
            Instant.now().toString()));
        return defaultsFile();
    }

    public List<String> listPresets() {
        Path presets = presetsDir();
        if (!Files.isDirectory(presets)) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        try (Stream<Path> files = Files.list(presets)) {
            files.map(path -> path.getFileName().toString())
                .filter(name -> name.endsWith(".json"))
                .map(name -> name.substring(0, name.length() - ".json".length()))
                .sorted()
                .forEach(out::add);
        } catch (IOException e) {
            AxonKeybindsCommon.LOGGER.warn("Could not list keybind presets in {}", presets, e);
        }
        return out;
    }

    public Path savePreset(String name) throws IOException {
        return savePreset(name, liveBindings(false));
    }

    public Path savePreset(String name, Map<String, String> bindings) throws IOException {
        Path file = presetsDir().resolve(slug(name) + ".json");
        write(file, new KeybindProfile(name, "1.0.0", false, bindings));
        return file;
    }

    public Optional<KeybindProfile> loadPreset(String name) {
        return readProfile(presetsDir().resolve(slug(name) + ".json"));
    }

    public static String slug(String name) {
        String slug = name.toLowerCase(Locale.ROOT).trim()
            .replaceAll("[^a-z0-9_-]+", "-")
            .replaceAll("^-+|-+$", "");
        return slug.isEmpty() ? "preset" : slug;
    }

    private static Map<String, String> liveBindings(boolean onlyModified) {
        IKeybindPlatformHelper platform = KeybindServices.PLATFORM;
        Map<String, String> out = new LinkedHashMap<>();
        for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) {
            InputConstants.Key key = platform.getBoundKey(mapping);
            if (!onlyModified || !key.equals(mapping.getDefaultKey())) {
                out.put(mapping.getName(), KeyNames.name(key));
            }
        }
        for (ExternalKeybind external : ExternalKeybinds.byId().values()) {
            try {
                InputConstants.Key key = external.key();
                if (!onlyModified || !key.equals(external.defaultKey())) {
                    out.putIfAbsent(external.id(), KeyNames.name(key));
                }
            } catch (RuntimeException | LinkageError e) {
                AxonKeybindsCommon.LOGGER.warn("Could not read hotkey {}", external.id(), e);
            }
        }
        return out;
    }

    private static String sha256(Path file) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));
        } catch (IOException | NoSuchAlgorithmException e) {
            return "";
        }
    }
}
