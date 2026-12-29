package it.axonos.check.server;

import it.axonos.core.history.ConfigHistoryModule;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;


public final class CheckHistory extends ConfigHistoryModule {

    public static final String MODULE = "check";

    public CheckHistory() {
        super(MODULE);
    }

    @Override
    public Merging merging(String document) {
        return Merging.ALWAYS;
    }

    @Override
    public void apply(MinecraftServer server, Consumer<@Nullable Throwable> done) {
        CheckServer.sendIgnoredToAll(server);
        done.accept(null);
    }
}
