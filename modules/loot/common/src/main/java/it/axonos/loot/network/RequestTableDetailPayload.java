package it.axonos.loot.network;

import io.netty.buffer.ByteBuf;
import it.axonos.loot.AxonLootCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

 
public record RequestTableDetailPayload(String tableId) implements CustomPacketPayload {

    public static final Type<RequestTableDetailPayload> TYPE = new Type<>(AxonLootCommon.id("request_table"));

    public static final StreamCodec<ByteBuf, RequestTableDetailPayload> STREAM_CODEC =
        ByteBufCodecs.stringUtf8(256).map(RequestTableDetailPayload::new, RequestTableDetailPayload::tableId);

    @Override
    public Type<RequestTableDetailPayload> type() {
        return TYPE;
    }
}
