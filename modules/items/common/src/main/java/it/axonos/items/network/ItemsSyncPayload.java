package it.axonos.items.network;

import io.netty.buffer.ByteBuf;
import it.axonos.items.AxonItemsCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;


public record ItemsSyncPayload(boolean open, String focus, List<String> rules, List<Integer> disabled, boolean deleteOwned)
    implements CustomPacketPayload {

    public static final Type<ItemsSyncPayload> TYPE = new Type<>(AxonItemsCommon.id("sync"));

    public static final StreamCodec<ByteBuf, ItemsSyncPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, ItemsSyncPayload::open,
        ByteBufCodecs.stringUtf8(512), ItemsSyncPayload::focus,
        ByteBufCodecs.stringUtf8(512).apply(ByteBufCodecs.list()), ItemsSyncPayload::rules,
        ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), ItemsSyncPayload::disabled,
        ByteBufCodecs.BOOL, ItemsSyncPayload::deleteOwned,
        ItemsSyncPayload::new);

    @Override
    public Type<ItemsSyncPayload> type() {
        return TYPE;
    }
}
