package it.axonos.core.history;

import it.axonos.core.platform.Services;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.nio.file.Path;


public final class AxonHistory {

    private static final HistoryBook<ConfigHistoryModule> PACK = book("pack");
    private static final HistoryBook<LocalHistoryModule> LOCAL = book("client");

    private AxonHistory() {
    }

    private static <M extends HistoryModule> HistoryBook<M> book(String name) {
        Path game = Services.PLATFORM.getConfigDir().toAbsolutePath().normalize().getParent();
        return new HistoryBook<>(new HistoryLog(game.resolve("local").resolve("axonos").resolve("history").resolve(name)),
            System::currentTimeMillis);
    }

    public static HistoryBook<ConfigHistoryModule> pack() {
        return PACK;
    }

    public static HistoryBook<LocalHistoryModule> local() {
        return LOCAL;
    }

    public static void track(String module, ServerPlayer author, HistoryNote note, HistoryBook.Edit edit) throws IOException {
        PACK.track(module, author.getScoreboardName(), note, edit);
    }
}
