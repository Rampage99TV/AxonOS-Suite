package it.axonos.loot.network;

import io.netty.buffer.ByteBuf;
import it.axonos.loot.AxonLootCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

 
public record LootResultPayload(String tableId, boolean success, String message) implements CustomPacketPayload {

    public static final Type<LootResultPayload> TYPE = new Type<>(AxonLootCommon.id("result"));

    public static final StreamCodec<ByteBuf, LootResultPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.stringUtf8(256), LootResultPayload::tableId,
        ByteBufCodecs.BOOL, LootResultPayload::success,
        ByteBufCodecs.stringUtf8(2048), LootResultPayload::message,
        LootResultPayload::new);

    @Override
    public Type<LootResultPayload> type() {
        return TYPE;
    }
}
