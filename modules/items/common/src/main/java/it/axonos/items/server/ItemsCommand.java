package it.axonos.items.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import it.axonos.core.network.AxonNetwork;
import it.axonos.items.network.ItemsSyncPayload;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;


public final class ItemsCommand {

    private static final SuggestionProvider<CommandSourceStack> ITEMS = SuggestionProviders.serverOnly((server, context, builder) ->
        SuggestionContext.suggestResource(BuiltInRegistries.ITEM.keySet(), builder));

    private ItemsCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("axonos")
            .then(Commands.literal("items")
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .executes(context -> open(context, ""))
                .then(Commands.literal("edit").then(Commands.argument("item", IdentifierArgument.id())
                    .suggests(ITEMS)
                    .executes(context -> open(context, IdentifierArgument.getId(context, "item").toString()))))));
    }

    private static int open(CommandContext<CommandSourceStack> context, String focus) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (!AxonNetwork.canSendToPlayer(player, ItemsSyncPayload.TYPE)) {
            context.getSource().sendFailure(Component.literal("AxonOS Items is not installed on your client."));
            return 0;
        }
        ServerItems.sync(player, true, focus);
        return 1;
    }
}
