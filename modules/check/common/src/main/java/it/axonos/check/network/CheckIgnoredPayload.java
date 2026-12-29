package it.axonos.check.network;

import io.netty.buffer.ByteBuf;
import it.axonos.check.AxonCheckCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;


public record CheckIgnoredPayload(boolean open, List<String> ignored, String error) implements CustomPacketPayload {

    public static final Type<CheckIgnoredPayload> TYPE = new Type<>(AxonCheckCommon.id("ignored"));

    public static final StreamCodec<ByteBuf, CheckIgnoredPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, CheckIgnoredPayload::open,
        ByteBufCodecs.stringUtf8(1024).apply(ByteBufCodecs.list()), CheckIgnoredPayload::ignored,
        ByteBufCodecs.stringUtf8(1024), CheckIgnoredPayload::error,
        CheckIgnoredPayload::new);

    @Override
    public Type<CheckIgnoredPayload> type() {
        return TYPE;
    }
}
