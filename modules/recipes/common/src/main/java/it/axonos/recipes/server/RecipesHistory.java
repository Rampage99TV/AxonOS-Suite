package it.axonos.recipes.server;

import it.axonos.core.history.ConfigHistoryModule;
import it.axonos.core.network.AxonNetwork;
import it.axonos.recipes.data.RecipeStorage;
import it.axonos.recipes.network.RecipeSyncPayload;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;


public final class RecipesHistory extends ConfigHistoryModule {

    public RecipesHistory() {
        super(RecipeStorage.MODULE);
    }

    @Override
    public Merging merging(String document) {
        return document.equals(RecipeStorage.DISABLED_FILE) ? Merging.ALWAYS : Merging.NEVER;
    }

    @Override
    public boolean isBusy() {
        return RecipeHotReloader.isReloading();
    }

    @Override
    public void apply(MinecraftServer server, Consumer<@Nullable Throwable> done) {
        boolean started = RecipeHotReloader.reload(server, error -> {
            server.getPlayerList().getPlayers().stream()
                .filter(player -> player.permissions().hasPermission(RecipeServerHandler.PERMISSION) && AxonNetwork.canSendToPlayer(player, RecipeSyncPayload.TYPE))
                .forEach(player -> AxonNetwork.sendToPlayer(player, RecipeServerHandler.snapshot(false, true, "")));
            done.accept(error);
        });
        if (!started) {
            done.accept(new IllegalStateException("A reload is already running"));
        }
    }
}
