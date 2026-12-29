package it.axonos.recipes.server;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import it.axonos.core.config.AxonConfigManager;
import it.axonos.core.history.AxonHistory;
import it.axonos.core.history.HistoryNote;
import it.axonos.core.network.AxonNetwork;
import it.axonos.core.util.AxonRegistryHelper;
import it.axonos.recipes.AxonRecipesCommon;
import it.axonos.recipes.data.CustomRecipeEntry;
import it.axonos.recipes.data.RecipeStorage;
import it.axonos.recipes.network.RecipeActionPayload;
import it.axonos.recipes.network.RecipeJsonPayload;
import it.axonos.recipes.network.RecipeSyncPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Recipe;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

 
public final class RecipeServerHandler {

     
    public static final int PERMISSION_LEVEL = 2;
    private static final String DEFAULT_ICON = "minecraft:crafting_table";
     
    public static final net.minecraft.server.permissions.Permission PERMISSION =
        net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER;

    private RecipeServerHandler() {
    }

     
    public static RecipeSyncPayload snapshot(boolean openEditor, boolean success, String message) {
        return snapshot(openEditor, "", success, message);
    }

    public static RecipeSyncPayload snapshot(boolean openEditor, String focus, boolean success, String message) {
        List<String> custom = new ArrayList<>();
        RecipeStorage.loadCustom().values().forEach(entry -> custom.add(entry.toJson().toString()));
        List<String> disabled = RecipeStorage.loadDisabled().stream().map(Identifier::toString).toList();
        return new RecipeSyncPayload(openEditor, focus, success, message, custom, disabled);
    }

    private static void reply(ServerPlayer player, boolean success, String message) {
        AxonNetwork.sendToPlayer(player, snapshot(false, success, message));
    }

     
    public static void handle(RecipeActionPayload payload, ServerPlayer player) {
        if (!player.permissions().hasPermission(PERMISSION)) {
            AxonRecipesCommon.LOGGER.warn("{} sent a recipe editor request without permission", player.getGameProfile().name());
            reply(player, false, "Operator permission level " + PERMISSION_LEVEL + " required");
            return;
        }
        MinecraftServer server = player.level().getServer();
        try {
            switch (payload.action()) {
                case SAVE -> save(server, player, payload.data());
                case DELETE -> delete(server, player, payload.recipeId());
                case DISABLE, ENABLE -> setDisabled(server, player, payload.recipeId(),
                    payload.action() == RecipeActionPayload.Action.DISABLE);
                case RELOAD -> reloadAndReply(server, player, "Recipes reloaded");
                case SYNC -> reply(player, true, "");
                case EXPORT -> export(server, player, payload.recipeId());
            }
        } catch (IOException e) {
            AxonRecipesCommon.LOGGER.error("Recipe editor action {} failed", payload.action(), e);
            reply(player, false, "I/O error: " + e.getMessage());
        } catch (RuntimeException e) {
            AxonRecipesCommon.LOGGER.error("Recipe editor action {} failed", payload.action(), e);
            reply(player, false, "Error: " + e.getMessage());
        }
    }

    private static void save(MinecraftServer server, ServerPlayer player, String data) throws IOException {
        CustomRecipeEntry entry = CustomRecipeEntry.fromJson(JsonParser.parseString(data));
        List<String> errors = new ArrayList<>(entry.validate());
        if (errors.isEmpty() && !entry.getKind().isModded()) {
             
            errors.addAll(checkRegistries(entry));
        }
        if (errors.isEmpty()) {
             
            JsonObject recipeJson = entry.toRecipeJson();
            DataResult<Recipe<?>> decoded = Recipe.DIRECT_CODEC.parse(server.registryAccess().createSerializationContext(JsonOps.INSTANCE), recipeJson);
            decoded.error().ifPresent(error -> errors.add(error.message()));
        }
        if (!errors.isEmpty()) {
            reply(player, false, "Not saved: " + String.join("; ", errors));
            return;
        }
        AxonHistory.track(RecipeStorage.MODULE, player, HistoryNote.of(HistoryNote.Action.SAVED, entry.getId(), icon(entry)),
            () -> RecipeStorage.save(entry));
        AxonRecipesCommon.LOGGER.info("{} saved custom recipe {} ({})", player.getGameProfile().name(), entry.getId(),
            RecipeStorage.displayPath(entry));
        reloadAndReply(server, player, "Saved " + entry.getId() + " & reloaded");
    }

     
    private static void export(MinecraftServer server, ServerPlayer player, String recipeId) {
        Identifier id = AxonRegistryHelper.parseId(recipeId);
        var holder = id == null ? java.util.Optional.<net.minecraft.world.item.crafting.RecipeHolder<?>>empty()
            : server.getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, id));
        if (holder.isEmpty()) {
            AxonNetwork.sendToPlayer(player, new RecipeJsonPayload(recipeId, "", "Recipe not loaded: " + recipeId));
            return;
        }
        DataResult<com.google.gson.JsonElement> encoded = Recipe.DIRECT_CODEC.encodeStart(
            server.registryAccess().createSerializationContext(JsonOps.INSTANCE), holder.get().value());
        String json = encoded.result().map(com.google.gson.JsonElement::toString).orElse("");
        String error = encoded.error().map(e -> "Cannot encode " + recipeId + ": " + e.message()).orElse("");
        if (json.length() > RecipeActionPayload.MAX_DATA_LENGTH) {
            json = "";
            error = "Recipe JSON too large to edit";
        }
        AxonNetwork.sendToPlayer(player, new RecipeJsonPayload(recipeId, json, error));
    }

     
    private static List<String> checkRegistries(CustomRecipeEntry entry) {
        List<String> errors = new ArrayList<>();
        if (AxonRegistryHelper.item(entry.getResult()).isEmpty()) {
            errors.add("Unknown output item " + entry.getResult());
        }
        for (String ingredient : entry.getIngredients()) {
            if (ingredient.isEmpty()) {
                continue;
            }
            if (CustomRecipeEntry.isTag(ingredient)) {
                Identifier tag = CustomRecipeEntry.tagId(ingredient);
                if (tag == null || !AxonRegistryHelper.tagHasItems(AxonRegistryHelper.itemTag(tag))) {
                    errors.add("Tag " + ingredient + " is empty or unknown");
                }
            } else if (AxonRegistryHelper.item(ingredient).isEmpty()) {
                errors.add("Unknown item " + ingredient);
            }
        }
        return errors;
    }

    private static String icon(CustomRecipeEntry entry) {
        return AxonRegistryHelper.item(entry.getResult()).isPresent() ? entry.getResult() : DEFAULT_ICON;
    }

    private static void delete(MinecraftServer server, ServerPlayer player, String recipeId) throws IOException {
        Identifier id = AxonRegistryHelper.parseId(recipeId);
        CustomRecipeEntry entry = id == null ? null : RecipeStorage.loadCustom().get(id);
        if (entry == null) {
            reply(player, false, "No custom recipe " + recipeId);
            return;
        }
        AxonHistory.track(RecipeStorage.MODULE, player, HistoryNote.of(HistoryNote.Action.DELETED, recipeId, icon(entry)),
            () -> RecipeStorage.delete(id));
        reloadAndReply(server, player, "Deleted " + recipeId + " & reloaded");
    }

    private static void setDisabled(MinecraftServer server, ServerPlayer player, String recipeId, boolean disable) throws IOException {
        Identifier id = AxonRegistryHelper.parseId(recipeId);
        if (id == null) {
            reply(player, false, "Invalid recipe id " + recipeId);
            return;
        }
        Set<Identifier> disabled = RecipeStorage.loadDisabled();
        boolean changed = disable ? disabled.add(id) : disabled.remove(id);
        if (!changed) {
            reply(player, true, recipeId + (disable ? " is already disabled" : " is not disabled"));
            return;
        }
        HistoryNote.Action action = disable ? HistoryNote.Action.DISABLED : HistoryNote.Action.ENABLED;
        AxonHistory.track(RecipeStorage.MODULE, player, HistoryNote.of(action, recipeId, DEFAULT_ICON), () -> RecipeStorage.saveDisabled(disabled));
        reloadAndReply(server, player, (disable ? "Disabled " : "Enabled ") + recipeId + " & reloaded");
    }

    private static void reloadAndReply(MinecraftServer server, ServerPlayer player, String message) {
        boolean started = RecipeHotReloader.reload(server, error -> {
            if (player.hasDisconnected()) {
                return;
            }
            if (error == null) {
                reply(player, true, message);
            } else {
                reply(player, false, "Saved, but reload failed: " + error.getMessage());
            }
        });
        if (!started) {
            reply(player, false, "A reload is already running, try again in a moment");
        }
    }

     
    public static String pretty(CustomRecipeEntry entry) {
        return AxonConfigManager.GSON.toJson(entry.toJson());
    }
}
