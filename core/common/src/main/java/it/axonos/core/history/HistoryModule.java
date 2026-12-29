package it.axonos.core.history;

import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.Map;


public interface HistoryModule {

    enum Merging {
        NEVER,
        WHILE_PRESENT,
        ALWAYS
    }

    String id();

    Map<String, String> read() throws IOException;

    void write(String document, @Nullable String content) throws IOException;

    default Merging merging(String document) {
        return Merging.NEVER;
    }
}
