package it.axonos.items.server;

import it.axonos.core.history.ConfigHistoryModule;
import it.axonos.core.history.HistoryNote;
import it.axonos.items.model.ItemSelector;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;


public final class ItemsHistory extends ConfigHistoryModule {

    public static final String MODULE = "items";

    public ItemsHistory() {
        super(MODULE);
    }

    public static HistoryNote note(@Nullable ItemSelector target, boolean enabled) {
        if (target == null) {
            return HistoryNote.of(HistoryNote.Action.OPTIONS, "", "minecraft:barrier");
        }
        String subject = target.positive().toString();
        boolean single = !subject.startsWith("#") && !subject.startsWith("@");
        return HistoryNote.of(enabled ? HistoryNote.Action.ENABLED : HistoryNote.Action.DISABLED, subject, single ? subject : "minecraft:barrier");
    }

    @Override
    public Merging merging(String document) {
        return Merging.ALWAYS;
    }

    @Override
    public boolean isBusy() {
        return ServerItems.isReloading();
    }

    @Override
    public void apply(MinecraftServer server, Consumer<@Nullable Throwable> done) {
        ServerItems.readAgain();
        done.accept(null);
    }
}
