package it.axonos.core.fabric.network;

import it.axonos.core.network.AxonNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

 
final class FabricClientNetworking {

    private FabricClientNetworking() {
    }

    static <T extends CustomPacketPayload> void registerReceiver(CustomPacketPayload.Type<T> type) {
        ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) -> AxonNetwork.dispatchClient(payload));
    }

    static boolean canSend(CustomPacketPayload.Type<?> type) {
        return Minecraft.getInstance().getConnection() != null && ClientPlayNetworking.canSend(type);
    }

    static void send(CustomPacketPayload payload) {
        ClientPlayNetworking.send(payload);
    }
}
