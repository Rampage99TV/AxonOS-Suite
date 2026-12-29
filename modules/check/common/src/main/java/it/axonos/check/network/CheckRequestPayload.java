package it.axonos.check.network;

import io.netty.buffer.ByteBuf;
import it.axonos.check.AxonCheckCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;


public record CheckRequestPayload(Action action, String key) implements CustomPacketPayload {

    public enum Action {
        RUN,
        IGNORE,
        RESTORE
    }

    public static final Type<CheckRequestPayload> TYPE = new Type<>(AxonCheckCommon.id("request"));

    private static final StreamCodec<ByteBuf, Action> ACTION_CODEC =
        ByteBufCodecs.VAR_INT.map(index -> Action.values()[Math.floorMod(index, Action.values().length)], Action::ordinal);

    public static final StreamCodec<ByteBuf, CheckRequestPayload> STREAM_CODEC = StreamCodec.composite(
        ACTION_CODEC, CheckRequestPayload::action,
        ByteBufCodecs.stringUtf8(1024), CheckRequestPayload::key,
        CheckRequestPayload::new);

    @Override
    public Type<CheckRequestPayload> type() {
        return TYPE;
    }
}
