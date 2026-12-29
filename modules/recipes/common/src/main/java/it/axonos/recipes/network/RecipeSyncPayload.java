package it.axonos.recipes.network;

import io.netty.buffer.ByteBuf;
import it.axonos.recipes.AxonRecipesCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

 
public record RecipeSyncPayload(boolean openEditor, String focus, boolean success, String message,
                                List<String> customEntries, List<String> disabledIds) implements CustomPacketPayload {

    public static final String NEW_PREFIX = "new ";

    public static final Type<RecipeSyncPayload> TYPE = new Type<>(AxonRecipesCommon.id("sync"));

    public static final StreamCodec<ByteBuf, RecipeSyncPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, RecipeSyncPayload::openEditor,
        ByteBufCodecs.stringUtf8(512), RecipeSyncPayload::focus,
        ByteBufCodecs.BOOL, RecipeSyncPayload::success,
        ByteBufCodecs.stringUtf8(1024), RecipeSyncPayload::message,
        ByteBufCodecs.stringUtf8(RecipeActionPayload.MAX_DATA_LENGTH).apply(ByteBufCodecs.list()), RecipeSyncPayload::customEntries,
        ByteBufCodecs.stringUtf8(256).apply(ByteBufCodecs.list()), RecipeSyncPayload::disabledIds,
        RecipeSyncPayload::new);

    @Override
    public Type<RecipeSyncPayload> type() {
        return TYPE;
    }
}
