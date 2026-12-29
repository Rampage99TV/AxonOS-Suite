package it.axonos.unify.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import it.axonos.core.network.AxonNetwork;
import it.axonos.unify.network.UnifySyncPayload;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;


public final class UnifyCommand {

    private static final SuggestionProvider<CommandSourceStack> TAGS = SuggestionProviders.serverOnly((server, context, builder) ->
        SuggestionContext.suggest(ServerUnify.groups().stream().map(group -> group.tag()).toList(), builder));

    private UnifyCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("axonos")
            .then(Commands.literal("unify")
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .executes(context -> open(context, UnifySyncPayload.Open.YES, ""))
                .then(Commands.literal("edit")
                    .then(Commands.argument("tag", IdentifierArgument.id()).suggests(TAGS)
                        .executes(context -> open(context, UnifySyncPayload.Open.ON_TOP,
                            IdentifierArgument.getId(context, "tag").toString()))))));
    }

    private static int open(CommandContext<CommandSourceStack> context, UnifySyncPayload.Open open, String focus) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (!AxonNetwork.canSendToPlayer(player, UnifySyncPayload.TYPE)) {
            context.getSource().sendFailure(Component.literal("AxonOS Unify is not installed on your client."));
            return 0;
        }
        ServerUnify.sync(player, open, focus);
        return 1;
    }
}
