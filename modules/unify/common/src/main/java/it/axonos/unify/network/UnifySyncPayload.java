package it.axonos.unify.network;

import io.netty.buffer.ByteBuf;
import it.axonos.unify.AxonUnifyCommon;
import it.axonos.unify.model.MaterialGroup;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


public record UnifySyncPayload(Open open, String focus, List<MaterialGroup> groups, Map<String, String> choices,
                               boolean hideInViewers, boolean convertInventories) implements CustomPacketPayload {

    public enum Open {
        NO,
        YES,
        ON_TOP
    }

    public static final Type<UnifySyncPayload> TYPE = new Type<>(AxonUnifyCommon.id("sync"));

    private static final StreamCodec<ByteBuf, Open> OPEN_CODEC =
        ByteBufCodecs.VAR_INT.map(index -> Open.values()[Math.floorMod(index, Open.values().length)], Open::ordinal);

    private static final StreamCodec<ByteBuf, MaterialGroup> GROUP_CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8, MaterialGroup::tag,
        ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), MaterialGroup::items,
        MaterialGroup::new);

    static final StreamCodec<ByteBuf, Map<String, String>> CHOICES_CODEC =
        ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.STRING_UTF8);

    public static final StreamCodec<ByteBuf, UnifySyncPayload> STREAM_CODEC = StreamCodec.composite(
        OPEN_CODEC, UnifySyncPayload::open,
        ByteBufCodecs.STRING_UTF8, UnifySyncPayload::focus,
        GROUP_CODEC.apply(ByteBufCodecs.list()), UnifySyncPayload::groups,
        CHOICES_CODEC, UnifySyncPayload::choices,
        ByteBufCodecs.BOOL, UnifySyncPayload::hideInViewers,
        ByteBufCodecs.BOOL, UnifySyncPayload::convertInventories,
        UnifySyncPayload::new);

    @Override
    public Type<UnifySyncPayload> type() {
        return TYPE;
    }
}
