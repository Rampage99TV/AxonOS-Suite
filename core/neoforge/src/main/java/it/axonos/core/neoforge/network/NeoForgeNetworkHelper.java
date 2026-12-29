package it.axonos.core.neoforge.network;

import it.axonos.core.AxonCoreCommon;
import it.axonos.core.network.AxonNetwork;
import it.axonos.core.network.INetworkHelper;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

 
public final class NeoForgeNetworkHelper implements INetworkHelper {

     
    public static final String PROTOCOL_VERSION = "1";

    private static boolean registered;

     
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
         
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION).optional();
        for (AxonNetwork.Serverbound<?> entry : AxonNetwork.serverbound()) {
            registerServerbound(registrar, entry);
        }
        for (AxonNetwork.Clientbound<?> entry : AxonNetwork.clientbound()) {
            registerClientbound(registrar, entry);
        }
        registered = true;
    }

    private static <T extends CustomPacketPayload> void registerServerbound(PayloadRegistrar registrar, AxonNetwork.Serverbound<T> entry) {
        registrar.playToServer(entry.type(), entry.codec(),
            (payload, context) -> entry.handler().handle(payload, (ServerPlayer) context.player()));
    }

    private static <T extends CustomPacketPayload> void registerClientbound(PayloadRegistrar registrar, AxonNetwork.Clientbound<T> entry) {
         
        registrar.playToClient(entry.type(), entry.codec(), (payload, context) -> AxonNetwork.dispatchClient(payload));
    }

    private static void warnIfLate(CustomPacketPayload.Type<?> type) {
        if (registered) {
            AxonCoreCommon.LOGGER.error("AxonOS payload {} registered after RegisterPayloadHandlersEvent: it will not work. "
                + "Register payloads from the mod constructor.", type.id());
        }
    }

    @Override
    public <T extends CustomPacketPayload> void onServerboundRegistered(AxonNetwork.Serverbound<T> entry) {
        warnIfLate(entry.type());
    }

    @Override
    public <T extends CustomPacketPayload> void onClientboundRegistered(AxonNetwork.Clientbound<T> entry) {
        warnIfLate(entry.type());
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
         
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(payload);
    }

    @Override
    public boolean canSendToServer(CustomPacketPayload.Type<?> type) {
        return FMLEnvironment.getDist().isClient() && NeoForgeClientNetworking.canSend(type);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    @Override
    public boolean canSendToPlayer(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return player.connection.hasChannel(type);
    }
}
