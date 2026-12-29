package it.axonos.core.history.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import it.axonos.core.history.AxonHistory;
import it.axonos.core.history.HistoryEntry;
import it.axonos.core.history.HistoryText;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import java.util.Optional;


public final class HistoryCommand {

    private HistoryCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("axonos")
            .then(Commands.literal("history").requires(HistoryCommand::canUse).executes(HistoryCommand::open))
            .then(Commands.literal("undo").requires(HistoryCommand::canUse).executes(context -> revert(context, true)))
            .then(Commands.literal("redo").requires(HistoryCommand::canUse).executes(context -> revert(context, false))));
    }

    private static boolean canUse(CommandSourceStack source) {
        return source.permissions().hasPermission(HistoryServerHandler.PERMISSION);
    }

    private static int open(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        if (HistoryServerHandler.open(context.getSource().getPlayerOrException())) {
            return 1;
        }
        context.getSource().sendFailure(HistoryText.of("no_client"));
        return 0;
    }

    private static int revert(CommandContext<CommandSourceStack> context, boolean undo) {
        CommandSourceStack source = context.getSource();
        Optional<HistoryEntry> entry = undo ? AxonHistory.pack().lastDone() : AxonHistory.pack().lastUndone();
        if (entry.isEmpty()) {
            source.sendFailure(HistoryText.of(undo ? "nothing_to_undo" : "nothing_to_redo"));
            return 0;
        }
        HistoryServerHandler.revert(source.getServer(), source.getTextName(), entry.get().id(), undo, (changed, message) -> {
            if (changed) {
                source.sendSuccess(() -> message, true);
            } else {
                source.sendFailure(message);
            }
        });
        return 1;
    }
}
