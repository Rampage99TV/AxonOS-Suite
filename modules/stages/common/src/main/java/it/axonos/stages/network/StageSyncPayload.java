package it.axonos.stages.network;

import io.netty.buffer.ByteBuf;
import it.axonos.stages.AxonStagesCommon;
import it.axonos.stages.model.StageDefinition;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;


public record StageSyncPayload(boolean open, String focus, List<String> definitions, List<String> unlocked) implements CustomPacketPayload {

    public static final Type<StageSyncPayload> TYPE = new Type<>(AxonStagesCommon.id("sync"));

    public static final StreamCodec<ByteBuf, StageSyncPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, StageSyncPayload::open,
        ByteBufCodecs.stringUtf8(256), StageSyncPayload::focus,
        ByteBufCodecs.stringUtf8(StageDefinition.MAX_JSON_LENGTH).apply(ByteBufCodecs.list()), StageSyncPayload::definitions,
        ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list()), StageSyncPayload::unlocked,
        StageSyncPayload::new);

    @Override
    public Type<StageSyncPayload> type() {
        return TYPE;
    }
}
