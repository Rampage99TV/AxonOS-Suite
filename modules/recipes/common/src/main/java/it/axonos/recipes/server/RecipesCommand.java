package it.axonos.recipes.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import it.axonos.core.network.AxonNetwork;
import it.axonos.recipes.network.RecipeSyncPayload;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

 
public final class RecipesCommand {

    private static final SuggestionProvider<CommandSourceStack> RECIPES = SuggestionProviders.serverOnly((server, context, builder) ->
        SuggestionContext.suggestResource(server.getRecipeManager().getRecipes().stream().map(recipe -> recipe.id().identifier()), builder));

    private static final SuggestionProvider<CommandSourceStack> ITEMS = SuggestionProviders.serverOnly((server, context, builder) ->
        SuggestionContext.suggestResource(BuiltInRegistries.ITEM.keySet(), builder));

    private RecipesCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("axonos")
            .then(Commands.literal("recipes")
                 
                .requires(Commands.hasPermission(new PermissionCheck.Require(RecipeServerHandler.PERMISSION)))
                .executes(context -> openEditor(context, ""))
                .then(Commands.literal("edit")
                    .then(Commands.argument("recipe", IdentifierArgument.id()).suggests(RECIPES)
                        .executes(context -> openEditor(context, IdentifierArgument.getId(context, "recipe").toString()))))
                .then(Commands.literal("new")
                    .then(Commands.argument("item", IdentifierArgument.id()).suggests(ITEMS)
                        .executes(context -> openEditor(context,
                            RecipeSyncPayload.NEW_PREFIX + IdentifierArgument.getId(context, "item")))))
                .then(Commands.literal("reload").executes(RecipesCommand::reload))));
    }

    private static int openEditor(CommandContext<CommandSourceStack> context, String focus) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (!AxonNetwork.canSendToPlayer(player, RecipeSyncPayload.TYPE)) {
            context.getSource().sendFailure(Component.literal("AxonOS Recipes is not installed on your client."));
            return 0;
        }
        AxonNetwork.sendToPlayer(player, RecipeServerHandler.snapshot(true, focus, true, ""));
        return 1;
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        boolean started = RecipeHotReloader.reload(source.getServer(), error -> {
            if (error == null) {
                source.sendSuccess(() -> Component.literal("AxonOS Recipes: recipes reloaded."), true);
            } else {
                source.sendFailure(Component.literal("AxonOS Recipes: reload failed, see the server log."));
            }
        });
        if (!started) {
            source.sendFailure(Component.literal("AxonOS Recipes: a reload is already running."));
            return 0;
        }
        return 1;
    }
}
