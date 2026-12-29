package it.axonos.stages.server;

import it.axonos.core.config.AxonConfigManager;
import it.axonos.stages.AxonStagesCommon;
import it.axonos.stages.model.StageDefinition;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;


public final class StageStorage {

    private StageStorage() {
    }

    private static Path dir() {
        return AxonConfigManager.moduleDir("stages");
    }

    private static Path file(String id) {
        if (!StageDefinition.isValidId(id)) {
            throw new IllegalArgumentException("Invalid stage id: " + id);
        }
        return dir().resolve(id + ".json");
    }

    public static Map<String, StageDefinition> load() {
        Map<String, StageDefinition> result = new LinkedHashMap<>();
        if (!Files.isDirectory(dir())) {
            return result;
        }
        List<Path> files = new ArrayList<>();
        try (Stream<Path> stream = Files.list(dir())) {
            stream.filter(path -> path.getFileName().toString().endsWith(".json")).sorted().forEach(files::add);
        } catch (IOException e) {
            AxonStagesCommon.LOGGER.error("Cannot list the stages in {}", dir(), e);
            return result;
        }
        for (Path path : files) {
            String fileName = path.getFileName().toString();
            String id = fileName.substring(0, fileName.length() - ".json".length());
            if (!StageDefinition.isValidId(id)) {
                AxonStagesCommon.LOGGER.warn("Ignoring stage file {}: use only a-z, 0-9, _, - and . in its name", path);
                continue;
            }
            AxonConfigManager.readJson(path).ifPresent(json -> {
                try {
                    StageDefinition stage = StageDefinition.fromJson(json);
                    stage.id = id;
                    result.put(id, stage);
                } catch (RuntimeException e) {
                    AxonStagesCommon.LOGGER.error("Ignoring malformed stage file {}: {}", path, e.getMessage());
                }
            });
        }
        return result;
    }

    public static void save(StageDefinition stage) throws IOException {
        AxonConfigManager.writeJson(file(stage.id), stage.toJson());
    }

    public static void delete(String id) throws IOException {
        Files.deleteIfExists(file(id));
    }
}
