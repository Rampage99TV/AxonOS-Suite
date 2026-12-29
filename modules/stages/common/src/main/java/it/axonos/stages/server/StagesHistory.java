package it.axonos.stages.server;

import it.axonos.core.history.ConfigHistoryModule;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;


public final class StagesHistory extends ConfigHistoryModule {

    public static final String MODULE = "stages";

    public StagesHistory() {
        super(MODULE);
    }

    @Override
    public Merging merging(String document) {
        return Merging.WHILE_PRESENT;
    }

    @Override
    public void apply(MinecraftServer server, Consumer<@Nullable Throwable> done) {
        ServerStages.reload();
        done.accept(null);
    }
}
