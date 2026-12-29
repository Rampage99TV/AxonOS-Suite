package it.axonos.core.history.network;

import io.netty.buffer.ByteBuf;
import it.axonos.core.AxonCoreCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;


public record HistoryRequestPayload(Action action, long entry) implements CustomPacketPayload {

    public enum Action {
        LIST,
        UNDO,
        REDO
    }

    public static final Type<HistoryRequestPayload> TYPE = new Type<>(AxonCoreCommon.id("history_request"));

    private static final StreamCodec<ByteBuf, Action> ACTION_CODEC =
        ByteBufCodecs.VAR_INT.map(index -> Action.values()[Math.floorMod(index, Action.values().length)], Action::ordinal);

    public static final StreamCodec<ByteBuf, HistoryRequestPayload> STREAM_CODEC = StreamCodec.composite(
        ACTION_CODEC, HistoryRequestPayload::action,
        ByteBufCodecs.VAR_LONG, HistoryRequestPayload::entry,
        HistoryRequestPayload::new);

    @Override
    public Type<HistoryRequestPayload> type() {
        return TYPE;
    }
}
