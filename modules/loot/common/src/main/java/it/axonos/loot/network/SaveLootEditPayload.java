package it.axonos.loot.network;

import io.netty.buffer.ByteBuf;
import it.axonos.loot.AxonLootCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

 
public record SaveLootEditPayload(Action action, String tableId, String editJson) implements CustomPacketPayload {

    public enum Action {
         
        SAVE,
         
        RESET,
         
        DISABLE,
         
        ENABLE
    }

    public static final Type<SaveLootEditPayload> TYPE = new Type<>(AxonLootCommon.id("save_edit"));

    private static final StreamCodec<ByteBuf, Action> ACTION_CODEC =
        ByteBufCodecs.VAR_INT.map(index -> Action.values()[Math.floorMod(index, Action.values().length)], Action::ordinal);

    public static final StreamCodec<ByteBuf, SaveLootEditPayload> STREAM_CODEC = StreamCodec.composite(
        ACTION_CODEC, SaveLootEditPayload::action,
        ByteBufCodecs.stringUtf8(256), SaveLootEditPayload::tableId,
        ByteBufCodecs.stringUtf8(TableDetailPayload.MAX_JSON_LENGTH), SaveLootEditPayload::editJson,
        SaveLootEditPayload::new);

    @Override
    public Type<SaveLootEditPayload> type() {
        return TYPE;
    }
}
