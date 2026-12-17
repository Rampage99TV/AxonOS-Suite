package it.axonos.recipes.network;

import io.netty.buffer.ByteBuf;
import it.axonos.recipes.AxonRecipesCommon;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

 
public record RecipeJsonPayload(String recipeId, String json, String error) implements CustomPacketPayload {

    public static final Type<RecipeJsonPayload> TYPE = new Type<>(AxonRecipesCommon.id("recipe_json"));

    public static final StreamCodec<ByteBuf, RecipeJsonPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.stringUtf8(256), RecipeJsonPayload::recipeId,
        ByteBufCodecs.stringUtf8(RecipeActionPayload.MAX_DATA_LENGTH), RecipeJsonPayload::json,
        ByteBufCodecs.stringUtf8(1024), RecipeJsonPayload::error,
        RecipeJsonPayload::new);

    @Override
    public Type<RecipeJsonPayload> type() {
        return TYPE;
    }
}
