package it.axonos.core.history;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;


public record HistoryRow(long id, long time, String module, String author, HistoryNote note, long undoneAt, int moreLines, List<String> lines) {

    private static final int MAX_LINES = 8;
    private static final int MAX_LINE = 160;

    public static final StreamCodec<ByteBuf, HistoryRow> STREAM_CODEC = StreamCodec.of((buffer, row) -> {
        ByteBufCodecs.VAR_LONG.encode(buffer, row.id);
        ByteBufCodecs.VAR_LONG.encode(buffer, row.time);
        ByteBufCodecs.STRING_UTF8.encode(buffer, row.module);
        ByteBufCodecs.STRING_UTF8.encode(buffer, row.author);
        ByteBufCodecs.VAR_INT.encode(buffer, row.note.action().ordinal());
        ByteBufCodecs.STRING_UTF8.encode(buffer, row.note.subject());
        ByteBufCodecs.STRING_UTF8.encode(buffer, row.note.icon());
        ByteBufCodecs.VAR_INT.encode(buffer, row.note.count());
        ByteBufCodecs.VAR_LONG.encode(buffer, row.undoneAt);
        ByteBufCodecs.VAR_INT.encode(buffer, row.moreLines);
        ByteBufCodecs.VAR_INT.encode(buffer, row.lines.size());
        row.lines.forEach(line -> ByteBufCodecs.STRING_UTF8.encode(buffer, line));
    }, buffer -> {
        long id = ByteBufCodecs.VAR_LONG.decode(buffer);
        long time = ByteBufCodecs.VAR_LONG.decode(buffer);
        String module = ByteBufCodecs.STRING_UTF8.decode(buffer);
        String author = ByteBufCodecs.STRING_UTF8.decode(buffer);
        HistoryNote.Action[] actions = HistoryNote.Action.values();
        HistoryNote.Action action = actions[Math.floorMod(ByteBufCodecs.VAR_INT.decode(buffer), actions.length)];
        HistoryNote note = new HistoryNote(action, ByteBufCodecs.STRING_UTF8.decode(buffer), ByteBufCodecs.STRING_UTF8.decode(buffer),
            ByteBufCodecs.VAR_INT.decode(buffer));
        long undoneAt = ByteBufCodecs.VAR_LONG.decode(buffer);
        int moreLines = ByteBufCodecs.VAR_INT.decode(buffer);
        int count = Math.min(MAX_LINES, ByteBufCodecs.VAR_INT.decode(buffer));
        List<String> lines = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            lines.add(ByteBufCodecs.STRING_UTF8.decode(buffer));
        }
        return new HistoryRow(id, time, module, author, note, undoneAt, moreLines, lines);
    });

    public static HistoryRow of(HistoryEntry entry) {
        List<String> all = HistoryMerge.describe(entry.changes());
        List<String> shown = all.stream().limit(MAX_LINES).map(line -> line.length() > MAX_LINE ? line.substring(0, MAX_LINE) + "..." : line).toList();
        return new HistoryRow(entry.id(), entry.time(), entry.module(), entry.author(), entry.note(), entry.undoneAt(),
            all.size() - shown.size(), shown);
    }

    public boolean undone() {
        return undoneAt > 0;
    }

    public Component title() {
        return HistoryText.title(module, note);
    }
}
