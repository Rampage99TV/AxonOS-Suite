package it.axonos.core.network;

import it.axonos.core.AxonCoreCommon;
import it.axonos.core.platform.Services;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

 
public final class AxonNetwork {

     
    @FunctionalInterface
    public interface ServerHandler<T extends CustomPacketPayload> {
        void handle(T payload, ServerPlayer player);
    }

     
    @FunctionalInterface
    public interface ClientHandler<T extends CustomPacketPayload> {
        void handle(T payload);
    }

     
    public record Serverbound<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type,
                                                            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                            ServerHandler<T> handler) {
    }

     
    public record Clientbound<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type,
                                                            StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
    }

    private static final List<Serverbound<?>> SERVERBOUND = new ArrayList<>();
    private static final List<Clientbound<?>> CLIENTBOUND = new ArrayList<>();
    private static final Map<CustomPacketPayload.Type<?>, ClientHandler<?>> CLIENT_HANDLERS = new ConcurrentHashMap<>();

    private AxonNetwork() {
    }

     
    public static synchronized <T extends CustomPacketPayload> void registerServerbound(
        CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, ServerHandler<T> handler) {
        Serverbound<T> entry = new Serverbound<>(type, codec, handler);
        SERVERBOUND.add(entry);
        Services.NETWORK.onServerboundRegistered(entry);
    }

     
    public static synchronized <T extends CustomPacketPayload> void registerClientbound(
        CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        Clientbound<T> entry = new Clientbound<>(type, codec);
        CLIENTBOUND.add(entry);
        Services.NETWORK.onClientboundRegistered(entry);
    }

     
    public static <T extends CustomPacketPayload> void setClientHandler(CustomPacketPayload.Type<T> type, ClientHandler<T> handler) {
        CLIENT_HANDLERS.put(type, handler);
    }

     
    public static void sendToServer(CustomPacketPayload payload) {
        Services.NETWORK.sendToServer(payload);
    }

     
    public static boolean canSendToServer(CustomPacketPayload.Type<?> type) {
        return Services.NETWORK.canSendToServer(type);
    }


    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        Services.NETWORK.sendToPlayer(player, payload);
    }

     
    public static boolean canSendToPlayer(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return Services.NETWORK.canSendToPlayer(player, type);
    }

     

     
    public static synchronized List<Serverbound<?>> serverbound() {
        return Collections.unmodifiableList(new ArrayList<>(SERVERBOUND));
    }

     
    public static synchronized List<Clientbound<?>> clientbound() {
        return Collections.unmodifiableList(new ArrayList<>(CLIENTBOUND));
    }

     
    @SuppressWarnings("unchecked")
    public static <T extends CustomPacketPayload> void dispatchClient(T payload) {
        ClientHandler<T> handler = (ClientHandler<T>) CLIENT_HANDLERS.get(payload.type());
        if (handler == null) {
            AxonCoreCommon.LOGGER.warn("No client handler for AxonOS payload {}", payload.type().id());
            return;
        }
        handler.handle(payload);
    }
}
