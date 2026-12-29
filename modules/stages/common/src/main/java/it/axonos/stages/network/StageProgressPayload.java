package it.axonos.stages.network;

import io.netty.buffer.ByteBuf;
import it.axonos.stages.AxonStagesCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;


public record StageProgressPayload(List<String> unlocked, String granted) implements CustomPacketPayload {

    public static final Type<StageProgressPayload> TYPE = new Type<>(AxonStagesCommon.id("progress"));

    public static final StreamCodec<ByteBuf, StageProgressPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list()), StageProgressPayload::unlocked,
        ByteBufCodecs.stringUtf8(64), StageProgressPayload::granted,
        StageProgressPayload::new);

    @Override
    public Type<StageProgressPayload> type() {
        return TYPE;
    }
}
