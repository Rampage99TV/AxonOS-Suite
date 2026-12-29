package it.axonos.items.network;

import io.netty.buffer.ByteBuf;
import it.axonos.items.AxonItemsCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;


public record ItemsEditPayload(Action action, String target, boolean value) implements CustomPacketPayload {

    public enum Action {
        SET_ENABLED,
        REMOVE_RULE,
        DELETE_OWNED
    }

    public static final Type<ItemsEditPayload> TYPE = new Type<>(AxonItemsCommon.id("edit"));

    private static final StreamCodec<ByteBuf, Action> ACTION_CODEC =
        ByteBufCodecs.VAR_INT.map(index -> Action.values()[Math.floorMod(index, Action.values().length)], Action::ordinal);

    public static final StreamCodec<ByteBuf, ItemsEditPayload> STREAM_CODEC = StreamCodec.composite(
        ACTION_CODEC, ItemsEditPayload::action,
        ByteBufCodecs.stringUtf8(512), ItemsEditPayload::target,
        ByteBufCodecs.BOOL, ItemsEditPayload::value,
        ItemsEditPayload::new);

    @Override
    public Type<ItemsEditPayload> type() {
        return TYPE;
    }
}
