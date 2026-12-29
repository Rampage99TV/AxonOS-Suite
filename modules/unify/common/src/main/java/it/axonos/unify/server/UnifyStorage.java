package it.axonos.unify.server;

import it.axonos.core.config.AxonConfigManager;
import it.axonos.unify.AxonUnifyCommon;
import it.axonos.unify.model.UnifySettings;

import java.io.IOException;
import java.nio.file.Path;


public final class UnifyStorage {

    private UnifyStorage() {
    }

    private static Path file() {
        return AxonConfigManager.moduleDir("unify").resolve("unify.json");
    }

    public static UnifySettings load() {
        return AxonConfigManager.readJson(file()).map(json -> {
            try {
                return UnifySettings.fromJson(json);
            } catch (RuntimeException e) {
                AxonUnifyCommon.LOGGER.error("Ignoring malformed {}: {}", file(), e.getMessage());
                return new UnifySettings();
            }
        }).orElseGet(UnifySettings::new);
    }

    public static void save(UnifySettings settings) throws IOException {
        AxonConfigManager.writeJson(file(), settings.toJson());
    }
}
