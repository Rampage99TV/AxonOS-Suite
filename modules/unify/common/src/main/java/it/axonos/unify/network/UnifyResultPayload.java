package it.axonos.unify.network;

import io.netty.buffer.ByteBuf;
import it.axonos.unify.AxonUnifyCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;


public record UnifyResultPayload(boolean success, String message) implements CustomPacketPayload {

    public static final Type<UnifyResultPayload> TYPE = new Type<>(AxonUnifyCommon.id("result"));

    public static final StreamCodec<ByteBuf, UnifyResultPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, UnifyResultPayload::success,
        ByteBufCodecs.STRING_UTF8, UnifyResultPayload::message,
        UnifyResultPayload::new);

    @Override
    public Type<UnifyResultPayload> type() {
        return TYPE;
    }
}
