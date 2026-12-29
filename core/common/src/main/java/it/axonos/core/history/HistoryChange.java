package it.axonos.core.history;

import org.jetbrains.annotations.Nullable;


public record HistoryChange(String document, @Nullable String before, @Nullable String after) {
}
