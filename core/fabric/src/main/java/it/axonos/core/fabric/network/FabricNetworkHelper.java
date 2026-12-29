package it.axonos.core.fabric.network;

import it.axonos.core.network.AxonNetwork;
import it.axonos.core.network.INetworkHelper;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

 
public final class FabricNetworkHelper implements INetworkHelper {

    private static boolean isClient() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }

    @Override
    public <T extends CustomPacketPayload> void onServerboundRegistered(AxonNetwork.Serverbound<T> entry) {
        PayloadTypeRegistry.serverboundPlay().register(entry.type(), entry.codec());
        ServerPlayNetworking.registerGlobalReceiver(entry.type(),
            (payload, context) -> entry.handler().handle(payload, context.player()));
    }

    @Override
    public <T extends CustomPacketPayload> void onClientboundRegistered(AxonNetwork.Clientbound<T> entry) {
        PayloadTypeRegistry.clientboundPlay().register(entry.type(), entry.codec());
        if (isClient()) {
            FabricClientNetworking.registerReceiver(entry.type());
        }
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        FabricClientNetworking.send(payload);
    }

    @Override
    public boolean canSendToServer(CustomPacketPayload.Type<?> type) {
        return isClient() && FabricClientNetworking.canSend(type);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    @Override
    public boolean canSendToPlayer(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return ServerPlayNetworking.canSend(player, type);
    }
}
