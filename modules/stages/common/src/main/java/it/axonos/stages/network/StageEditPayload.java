package it.axonos.stages.network;

import io.netty.buffer.ByteBuf;
import it.axonos.stages.AxonStagesCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;


public record StageEditPayload(Action action, String stageId, String data) implements CustomPacketPayload {

    public enum Action {
        SAVE,
        DELETE,
        TOGGLE_RECIPE
    }

    public static final int MAX_EDIT_LENGTH = 30_000;

    public static final Type<StageEditPayload> TYPE = new Type<>(AxonStagesCommon.id("edit"));

    private static final StreamCodec<ByteBuf, Action> ACTION_CODEC =
        ByteBufCodecs.VAR_INT.map(index -> Action.values()[Math.floorMod(index, Action.values().length)], Action::ordinal);

    public static final StreamCodec<ByteBuf, StageEditPayload> STREAM_CODEC = StreamCodec.composite(
        ACTION_CODEC, StageEditPayload::action,
        ByteBufCodecs.stringUtf8(256), StageEditPayload::stageId,
        ByteBufCodecs.stringUtf8(MAX_EDIT_LENGTH), StageEditPayload::data,
        StageEditPayload::new);

    @Override
    public Type<StageEditPayload> type() {
        return TYPE;
    }
}
