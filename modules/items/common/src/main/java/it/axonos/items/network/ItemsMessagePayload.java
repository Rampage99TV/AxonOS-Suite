package it.axonos.items.network;

import io.netty.buffer.ByteBuf;
import it.axonos.items.AxonItemsCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;


public record ItemsMessagePayload(boolean success, String message) implements CustomPacketPayload {

    public static final Type<ItemsMessagePayload> TYPE = new Type<>(AxonItemsCommon.id("message"));

    public static final StreamCodec<ByteBuf, ItemsMessagePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, ItemsMessagePayload::success,
        ByteBufCodecs.stringUtf8(1024), ItemsMessagePayload::message,
        ItemsMessagePayload::new);

    @Override
    public Type<ItemsMessagePayload> type() {
        return TYPE;
    }
}
