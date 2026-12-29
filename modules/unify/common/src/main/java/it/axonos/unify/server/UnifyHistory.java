package it.axonos.unify.server;

import it.axonos.core.history.ConfigHistoryModule;
import it.axonos.core.history.HistoryNote;
import it.axonos.unify.model.UnifySettings;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.TreeSet;
import java.util.function.Consumer;


public final class UnifyHistory extends ConfigHistoryModule {

    public static final String MODULE = "unify";

    public UnifyHistory() {
        super(MODULE);
    }

    public static HistoryNote note(UnifySettings before, UnifySettings after) {
        TreeSet<String> changed = new TreeSet<>(before.choices.keySet());
        changed.addAll(after.choices.keySet());
        changed.removeIf(tag -> Objects.equals(before.choices.get(tag), after.choices.get(tag)));
        if (changed.isEmpty()) {
            return HistoryNote.of(HistoryNote.Action.OPTIONS, "", "minecraft:copper_ingot");
        }
        String first = changed.first();
        String icon = after.choices.getOrDefault(first, before.choices.getOrDefault(first, ""));
        return changed.size() == 1 ? HistoryNote.of(HistoryNote.Action.CHANGED, first, icon)
            : HistoryNote.many(HistoryNote.Action.CHANGED, changed.size(), icon);
    }

    @Override
    public Merging merging(String document) {
        return Merging.ALWAYS;
    }

    @Override
    public boolean isBusy() {
        return UnifyServerHandler.isReloading();
    }

    @Override
    public void apply(MinecraftServer server, Consumer<@Nullable Throwable> done) {
        UnifyServerHandler.use(server, UnifyStorage.load(), done);
    }
}
