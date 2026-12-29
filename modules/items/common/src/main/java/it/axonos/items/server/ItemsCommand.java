package it.axonos.items.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import it.axonos.core.network.AxonNetwork;
import it.axonos.items.network.ItemsSyncPayload;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;


public final class ItemsCommand {

    private ItemsCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("axonos")
            .then(Commands.literal("items")
                .requires(source -> source.hasPermission(ItemsServerHandler.PERMISSION_LEVEL))
                .executes(context -> open(context, ""))
                .then(Commands.literal("edit").then(Commands.argument("item", ResourceLocationArgument.id())
                    .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(BuiltInRegistries.ITEM.keySet(), builder))
                    .executes(context -> open(context, ResourceLocationArgument.getId(context, "item").toString()))))));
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
