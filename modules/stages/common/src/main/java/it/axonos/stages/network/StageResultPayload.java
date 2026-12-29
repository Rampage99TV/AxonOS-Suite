package it.axonos.stages.network;

import io.netty.buffer.ByteBuf;
import it.axonos.stages.AxonStagesCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;


public record StageResultPayload(boolean success, String stageId, String message) implements CustomPacketPayload {

    public static final Type<StageResultPayload> TYPE = new Type<>(AxonStagesCommon.id("result"));

    public static final StreamCodec<ByteBuf, StageResultPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, StageResultPayload::success,
        ByteBufCodecs.stringUtf8(256), StageResultPayload::stageId,
        ByteBufCodecs.stringUtf8(1024), StageResultPayload::message,
        StageResultPayload::new);

    @Override
    public Type<StageResultPayload> type() {
        return TYPE;
    }
}
