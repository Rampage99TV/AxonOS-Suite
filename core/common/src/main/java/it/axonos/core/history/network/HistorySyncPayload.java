package it.axonos.core.history.network;

import it.axonos.core.AxonCoreCommon;
import it.axonos.core.history.HistoryRow;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;


public record HistorySyncPayload(boolean open, boolean changed, Component message, List<HistoryRow> rows) implements CustomPacketPayload {

    public static final Type<HistorySyncPayload> TYPE = new Type<>(AxonCoreCommon.id("history_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HistorySyncPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, HistorySyncPayload::open,
        ByteBufCodecs.BOOL, HistorySyncPayload::changed,
        ComponentSerialization.STREAM_CODEC, HistorySyncPayload::message,
        HistoryRow.STREAM_CODEC.apply(ByteBufCodecs.list()), HistorySyncPayload::rows,
        HistorySyncPayload::new);

    @Override
    public Type<HistorySyncPayload> type() {
        return TYPE;
    }
}
