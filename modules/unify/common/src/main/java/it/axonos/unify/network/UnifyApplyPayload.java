package it.axonos.unify.network;

import io.netty.buffer.ByteBuf;
import it.axonos.unify.AxonUnifyCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.Map;


public record UnifyApplyPayload(boolean first, boolean last, Map<String, String> changes, boolean hideInViewers,
                                boolean convertInventories) implements CustomPacketPayload {

    public static final int MAX_CHANGES = 200;

    public static final Type<UnifyApplyPayload> TYPE = new Type<>(AxonUnifyCommon.id("apply"));

    public static final StreamCodec<ByteBuf, UnifyApplyPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, UnifyApplyPayload::first,
        ByteBufCodecs.BOOL, UnifyApplyPayload::last,
        UnifySyncPayload.CHOICES_CODEC, UnifyApplyPayload::changes,
        ByteBufCodecs.BOOL, UnifyApplyPayload::hideInViewers,
        ByteBufCodecs.BOOL, UnifyApplyPayload::convertInventories,
        UnifyApplyPayload::new);

    @Override
    public Type<UnifyApplyPayload> type() {
        return TYPE;
    }
}
