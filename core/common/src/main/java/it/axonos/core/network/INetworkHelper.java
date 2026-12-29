package it.axonos.core.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

 
public interface INetworkHelper {

     
    <T extends CustomPacketPayload> void onServerboundRegistered(AxonNetwork.Serverbound<T> entry);

     
    <T extends CustomPacketPayload> void onClientboundRegistered(AxonNetwork.Clientbound<T> entry);

     
    void sendToServer(CustomPacketPayload payload);

     
    boolean canSendToServer(CustomPacketPayload.Type<?> type);


    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

     
    boolean canSendToPlayer(ServerPlayer player, CustomPacketPayload.Type<?> type);
}
