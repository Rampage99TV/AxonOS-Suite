package it.axonos.items.server;

import it.axonos.core.config.AxonConfigManager;
import it.axonos.items.AxonItemsCommon;
import it.axonos.items.model.ItemRules;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;


public final class ItemsStorage {

    private ItemsStorage() {
    }

    private static Path file() {
        return AxonConfigManager.moduleDir("items").resolve("disabled.json");
    }

    public static Optional<ItemRules> load() {
        if (!Files.isRegularFile(file())) {
            return Optional.of(new ItemRules());
        }
        return AxonConfigManager.readJson(file()).flatMap(json -> {
            try {
                return Optional.of(ItemRules.fromJson(json));
            } catch (RuntimeException e) {
                AxonItemsCommon.LOGGER.error("Ignoring malformed {}: {}", file(), e.getMessage());
                return Optional.empty();
            }
        });
    }

    public static void save(ItemRules rules) throws IOException {
        AxonConfigManager.writeJson(file(), rules.toJson());
    }
}
