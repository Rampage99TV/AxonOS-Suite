package it.axonos.recipes.mixin;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import it.axonos.recipes.AxonRecipesCommon;
import it.axonos.recipes.server.RecipeInjector;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.StrictJsonParser;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

 
@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {

    @Redirect(
        method = "prepare",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/packs/resources/SimpleJsonResourceReloadListener;scanDirectory(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/resources/FileToIdConverter;Lcom/mojang/serialization/DynamicOps;Lcom/mojang/serialization/Codec;Ljava/util/Map;)V"))
    private <T> void axonos_recipes$scanWithCustomRecipes(ResourceManager manager, FileToIdConverter lister,
                                                         DynamicOps<JsonElement> ops, Codec<T> codec, Map<Identifier, T> result) {
        Map<Identifier, JsonElement> jsons = new HashMap<>();
        for (Map.Entry<Identifier, Resource> entry : lister.listMatchingResources(manager).entrySet()) {
            Identifier id = lister.fileToId(entry.getKey());
            try (Reader reader = entry.getValue().openAsReader()) {
                jsons.put(id, StrictJsonParser.parse(reader));
            } catch (Exception e) {
                AxonRecipesCommon.LOGGER.error("Couldn't parse data file '{}' from '{}'", id, entry.getKey(), e);
            }
        }
        RecipeInjector.apply(jsons).forEach((id, json) -> codec.parse(ops, json)
            .ifSuccess(parsed -> result.put(id, parsed))
            .ifError(error -> AxonRecipesCommon.LOGGER.error("Couldn't parse data file '{}': {}", id, error.message())));
    }
}
