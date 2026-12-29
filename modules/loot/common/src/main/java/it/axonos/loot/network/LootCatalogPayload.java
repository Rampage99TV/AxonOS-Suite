package it.axonos.loot.network;

import io.netty.buffer.ByteBuf;
import it.axonos.loot.AxonLootCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

 
public record LootCatalogPayload(boolean open, String focus, List<Row> rows) implements CustomPacketPayload {

    public static final int FLAG_MODIFIED = 1;
    public static final int FLAG_OVERRIDE = 2;
    public static final int FLAG_DISABLED = 4;

    public static final Type<LootCatalogPayload> TYPE = new Type<>(AxonLootCommon.id("catalog"));

     
    public record Row(String id, int flags) {

        public static final StreamCodec<ByteBuf, Row> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(256), Row::id,
            ByteBufCodecs.VAR_INT, Row::flags,
            Row::new);

        public boolean modified() {
            return (flags & FLAG_MODIFIED) != 0;
        }

        public boolean override() {
            return (flags & FLAG_OVERRIDE) != 0;
        }

        public boolean disabled() {
            return (flags & FLAG_DISABLED) != 0;
        }
    }

    public static final StreamCodec<ByteBuf, LootCatalogPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, LootCatalogPayload::open,
        ByteBufCodecs.stringUtf8(256), LootCatalogPayload::focus,
        Row.STREAM_CODEC.apply(ByteBufCodecs.list()), LootCatalogPayload::rows,
        LootCatalogPayload::new);

    @Override
    public Type<LootCatalogPayload> type() {
        return TYPE;
    }
}
