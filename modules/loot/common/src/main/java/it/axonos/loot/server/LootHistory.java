package it.axonos.loot.server;

import it.axonos.core.history.ConfigHistoryModule;
import it.axonos.loot.AxonLootCommon;
import it.axonos.loot.platform.ILootPlatformHelper;
import it.axonos.loot.platform.LootServices;
import it.axonos.loot.storage.LootStorageManager;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;


public final class LootHistory extends ConfigHistoryModule {

    public LootHistory() {
        super(AxonLootCommon.CONFIG_NAME);
    }

    @Override
    public Merging merging(String document) {
        return document.equals(LootStorageManager.DISABLED_FILE) ? Merging.ALWAYS : Merging.NEVER;
    }

    @Override
    public boolean isBusy() {
        return ILootPlatformHelper.RELOADING.get();
    }

    @Override
    public void apply(MinecraftServer server, Consumer<@Nullable Throwable> done) {
        LootStorageManager.invalidate();
        boolean started = LootServices.PLATFORM.reloadServer(server, error -> {
            server.getPlayerList().getPlayers().stream().filter(LootPermissions::canEdit)
                .forEach(player -> LootServices.PLATFORM.sendToPlayer(player, LootServerHandler.catalog(server, false, "")));
            done.accept(error);
        });
        if (!started) {
            done.accept(new IllegalStateException("A reload is already running"));
        }
    }
}
