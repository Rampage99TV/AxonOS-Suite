package it.axonos.core.history;

import it.axonos.core.config.AxonConfigManager;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.Stream;


public abstract class ConfigHistoryModule implements HistoryModule {

    private final String id;

    protected ConfigHistoryModule(String id) {
        this.id = id;
    }

    @Override
    public final String id() {
        return id;
    }

    protected Path directory() {
        return AxonConfigManager.moduleDir(id);
    }

    @Override
    public Map<String, String> read() throws IOException {
        Map<String, String> documents = new TreeMap<>();
        Path root = directory();
        if (!Files.isDirectory(root)) {
            return documents;
        }
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(path -> path.getFileName().toString().endsWith(".json") && Files.isRegularFile(path)).toList()) {
                documents.put(root.relativize(file).toString().replace('\\', '/'), Files.readString(file));
            }
        }
        return documents;
    }

    @Override
    public void write(String document, @Nullable String content) throws IOException {
        Path root = directory().toAbsolutePath().normalize();
        Path file = root.resolve(document).normalize();
        if (!file.startsWith(root)) {
            throw new IOException("Outside the config folder: " + document);
        }
        if (content == null) {
            Files.deleteIfExists(file);
        } else {
            AxonConfigManager.writeString(file, content);
        }
    }

    public boolean isBusy() {
        return false;
    }

    public abstract void apply(MinecraftServer server, Consumer<@Nullable Throwable> done);
}
