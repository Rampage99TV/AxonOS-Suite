package it.axonos.core.history;

import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;


class HistoryBookTest {

    private static final HistoryNote NOTE = HistoryNote.of(HistoryNote.Action.SAVED, "x", "");

    private static final class Files implements HistoryModule {

        private final Map<String, String> documents = new LinkedHashMap<>();
        private String broken = "";

        @Override
        public String id() {
            return "test";
        }

        @Override
        public Map<String, String> read() {
            return new LinkedHashMap<>(documents);
        }

        @Override
        public void write(String document, @Nullable String content) throws IOException {
            if (document.equals(broken)) {
                broken = "";
                throw new IOException("disk full");
            }
            if (content == null) {
                documents.remove(document);
            } else {
                documents.put(document, content);
            }
        }

        @Override
        public Merging merging(String document) {
            return document.startsWith("list") ? Merging.ALWAYS : document.startsWith("stage") ? Merging.WHILE_PRESENT : Merging.NEVER;
        }
    }

    @TempDir
    private Path folder;
    private final Files files = new Files();
    private final AtomicLong clock = new AtomicLong();
    private HistoryBook<Files> book;

    @BeforeEach
    void open() {
        book = new HistoryBook<>(new HistoryLog(folder), clock::incrementAndGet);
        book.register(files);
    }

    private long set(String document, @Nullable String content) throws IOException {
        book.track("test", "dev", NOTE, () -> files.write(document, content));
        return book.entries().get(book.entries().size() - 1).id();
    }

    private static String flat(@Nullable String json) {
        return json == null ? "" : json.replaceAll("\\s", "");
    }

    @Test
    void undoesAndRedoesAWholeFile() throws IOException {
        long created = set("a", "1");
        long edited = set("a", "2");
        assertFalse(book.revert(created, true).success());
        assertEquals("2", files.documents.get("a"));
        assertTrue(book.revert(edited, true).success());
        assertEquals("1", files.documents.get("a"));
        assertTrue(book.revert(created, true).success());
        assertNull(files.documents.get("a"));
        assertFalse(book.revert(edited, false).success());
        assertTrue(book.revert(created, false).success());
        assertTrue(book.revert(edited, false).success());
        assertEquals("2", files.documents.get("a"));
        assertFalse(book.revert(edited, false).success());
    }

    @Test
    void undoesAnOldEntryOfASharedList() throws IOException {
        long first = set("list", "[\"a\"]");
        set("list", "[\"a\",\"b\"]");
        assertTrue(book.revert(first, true).success());
        assertEquals("[\"b\"]", flat(files.documents.get("list")));
        assertTrue(book.revert(first, false).success());
        assertEquals("[\"b\",\"a\"]", flat(files.documents.get("list")));
    }

    @Test
    void mergesObjectsKeyByKey() throws IOException {
        set("list", "{\"choices\":{\"tin\":\"x\"}}");
        long copper = set("list", "{\"choices\":{\"tin\":\"x\",\"copper\":\"y\"}}");
        long tin = set("list", "{\"choices\":{\"tin\":\"z\",\"copper\":\"y\"}}");
        assertTrue(book.revert(copper, true).success());
        assertEquals("{\"choices\":{\"tin\":\"z\"}}", flat(files.documents.get("list")));
        set("list", "{\"choices\":{\"tin\":\"w\"}}");
        assertFalse(book.revert(tin, true).success());
    }

    @Test
    void neverBringsBackHalfAStage() throws IOException {
        set("stage", "{\"recipes\":[\"a\"]}");
        long edited = set("stage", "{\"recipes\":[\"a\",\"b\"]}");
        long deleted = set("stage", null);
        assertFalse(book.revert(edited, true).success());
        assertNull(files.documents.get("stage"));
        assertTrue(book.revert(deleted, true).success());
        assertTrue(book.revert(edited, true).success());
        assertEquals("[\"a\"]", flat(files.documents.get("stage")).replaceAll(".*(\\[.*]).*", "$1"));
    }

    @Test
    void refusesWhenTheFileWasEditedByHand() throws IOException {
        long saved = set("a", "1");
        files.documents.put("a", "9");
        assertFalse(book.revert(saved, true).success());
        assertEquals("9", files.documents.get("a"));
    }

    @Test
    void putsEverythingBackWhenAWriteFails() throws IOException {
        book.track("test", "dev", NOTE, () -> {
            files.write("a", "1");
            files.write("b", "1");
        });
        files.broken = "b";
        assertFalse(book.revert(1, true).success());
        assertEquals(Map.of("a", "1", "b", "1"), files.documents);
        assertFalse(book.entries().get(0).undone());
    }

    @Test
    void picksTheRightEntryForTheCommands() throws IOException {
        long first = set("a", "1");
        long second = set("b", "1");
        assertTrue(book.lastUndone().isEmpty());
        book.revert(book.lastDone().orElseThrow().id(), true);
        book.revert(book.lastDone().orElseThrow().id(), true);
        assertTrue(book.lastDone().isEmpty());
        assertEquals(first, book.lastUndone().orElseThrow().id());
        book.revert(first, false);
        assertEquals(second, book.lastUndone().orElseThrow().id());
        set("c", "1");
        assertTrue(book.lastUndone().isEmpty());
    }

    @Test
    void survivesARestartAndStaysWithinTheLimit() throws IOException {
        for (int value = 0; value < HistoryLog.LIMIT + 5; value++) {
            set("a", String.valueOf(value));
        }
        long last = book.lastDone().orElseThrow().id();
        book.revert(last, true);
        HistoryLog reopened = new HistoryLog(folder);
        assertEquals(book.entries(), reopened.entries());
        assertEquals(HistoryLog.LIMIT, reopened.entries().size());
        assertTrue(reopened.find(last).orElseThrow().undone());
    }

    @Test
    void describesWhatChanged() {
        assertEquals(List.of("+ recipes: b", "name: Old -> New"), HistoryMerge.describe(List.of(new HistoryChange("stage",
            "{\"recipes\":[\"a\"],\"name\":\"Old\"}", "{\"recipes\":[\"a\",\"b\"],\"name\":\"New\",\"items\":[],\"text\":\"\"}"))));
        assertEquals(List.of("- a"), HistoryMerge.describe(List.of(new HistoryChange("list", "[\"a\"]", null))));
    }

    @Test
    void ignoresEditsThatChangeNothing() throws IOException {
        set("a", "1");
        book.track("test", "dev", NOTE, () -> files.write("a", "1"));
        assertEquals(1, book.entries().size());
    }
}
