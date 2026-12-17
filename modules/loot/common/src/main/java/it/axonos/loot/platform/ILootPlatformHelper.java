package it.axonos.loot.platform;

import it.axonos.core.network.AxonNetwork;
import it.axonos.loot.AxonLootCommon;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

 
public interface ILootPlatformHelper {

     
    AtomicBoolean RELOADING = new AtomicBoolean();

     
    String getPlatformName();

     
    void registerLootHooks();

     
    default void sendToServer(CustomPacketPayload payload) {
        AxonNetwork.sendToServer(payload);
    }

     
    default boolean sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (!AxonNetwork.canSendToPlayer(player, payload.type())) {
            return false;
        }
        AxonNetwork.sendToPlayer(player, payload);
        return true;
    }

     
    default boolean reloadServer(MinecraftServer server, Consumer<@Nullable Throwable> onDone) {
        if (!RELOADING.compareAndSet(false, true)) {
            return false;
        }
        server.reloadResources(server.getPackRepository().getSelectedIds())
            .whenComplete((ignored, error) -> server.execute(() -> {
                RELOADING.set(false);
                if (error != null) {
                    AxonLootCommon.LOGGER.warn("AxonOS Loot hot-reload failed", error);
                }
                onDone.accept(error);
            }));
        return true;
    }
}
