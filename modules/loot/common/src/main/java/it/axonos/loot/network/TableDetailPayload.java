package it.axonos.loot.network;

import io.netty.buffer.ByteBuf;
import it.axonos.loot.AxonLootCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

 
public record TableDetailPayload(String tableId, String viewJson, String editJson, boolean disabled, String filePath)
    implements CustomPacketPayload {

    public static final int MAX_JSON_LENGTH = 1 << 19;

    public static final Type<TableDetailPayload> TYPE = new Type<>(AxonLootCommon.id("table_detail"));

    public static final StreamCodec<ByteBuf, TableDetailPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.stringUtf8(256), TableDetailPayload::tableId,
        ByteBufCodecs.stringUtf8(MAX_JSON_LENGTH), TableDetailPayload::viewJson,
        ByteBufCodecs.stringUtf8(MAX_JSON_LENGTH), TableDetailPayload::editJson,
        ByteBufCodecs.BOOL, TableDetailPayload::disabled,
        ByteBufCodecs.stringUtf8(1024), TableDetailPayload::filePath,
        TableDetailPayload::new);

    @Override
    public Type<TableDetailPayload> type() {
        return TYPE;
    }
}
