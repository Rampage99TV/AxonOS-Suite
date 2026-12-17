package it.axonos.recipes.network;

import io.netty.buffer.ByteBuf;
import it.axonos.recipes.AxonRecipesCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

 
public record RecipeActionPayload(Action action, String recipeId, String data) implements CustomPacketPayload {

     
    public enum Action {
         
        SAVE,
         
        DELETE,
         
        DISABLE,
         
        ENABLE,
         
        RELOAD,
         
        SYNC,
         
        EXPORT
    }

    public static final int MAX_DATA_LENGTH = 1 << 16;

    public static final Type<RecipeActionPayload> TYPE = new Type<>(AxonRecipesCommon.id("action"));

    private static final StreamCodec<ByteBuf, Action> ACTION_CODEC =
        ByteBufCodecs.VAR_INT.map(i -> Action.values()[Math.floorMod(i, Action.values().length)], Action::ordinal);

    public static final StreamCodec<ByteBuf, RecipeActionPayload> STREAM_CODEC = StreamCodec.composite(
        ACTION_CODEC, RecipeActionPayload::action,
        ByteBufCodecs.stringUtf8(256), RecipeActionPayload::recipeId,
        ByteBufCodecs.stringUtf8(MAX_DATA_LENGTH), RecipeActionPayload::data,
        RecipeActionPayload::new);

    public static RecipeActionPayload of(Action action, String recipeId) {
        return new RecipeActionPayload(action, recipeId, "");
    }

    @Override
    public Type<RecipeActionPayload> type() {
        return TYPE;
    }
}
