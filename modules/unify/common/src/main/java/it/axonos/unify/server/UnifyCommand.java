package it.axonos.unify.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import it.axonos.core.network.AxonNetwork;
import it.axonos.unify.network.UnifySyncPayload;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;


public final class UnifyCommand {

    private static final SuggestionProvider<CommandSourceStack> TAGS = (context, builder) ->
        SharedSuggestionProvider.suggest(ServerUnify.groups().stream().map(group -> group.tag()), builder);

    private UnifyCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("axonos")
            .then(Commands.literal("unify")
                .requires(source -> source.hasPermission(UnifyServerHandler.PERMISSION_LEVEL))
                .executes(context -> open(context, UnifySyncPayload.Open.YES, ""))
                .then(Commands.literal("edit")
                    .then(Commands.argument("tag", ResourceLocationArgument.id()).suggests(TAGS)
                        .executes(context -> open(context, UnifySyncPayload.Open.ON_TOP,
                            ResourceLocationArgument.getId(context, "tag").toString()))))));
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
