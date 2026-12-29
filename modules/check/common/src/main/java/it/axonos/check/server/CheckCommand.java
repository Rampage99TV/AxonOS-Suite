package it.axonos.check.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import it.axonos.check.analysis.Finding;
import it.axonos.check.network.CheckIgnoredPayload;
import it.axonos.core.network.AxonNetwork;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Set;


public final class CheckCommand {

    private CheckCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("axonos")
            .then(Commands.literal("check")
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .executes(CheckCommand::open)
                .then(Commands.literal("run").executes(CheckCommand::run))));
    }

    private static int open(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (!AxonNetwork.canSendToPlayer(player, CheckIgnoredPayload.TYPE)) {
            context.getSource().sendFailure(Component.literal("AxonOS Check is not installed on your client."));
            return 0;
        }
        CheckServer.open(player);
        return 1;
    }

    private static int run(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        source.sendSuccess(() -> Component.literal("AxonOS Check: checking the pack..."), false);
        CheckServer.run(source.getServer()).whenCompleteAsync((findings, error) -> {
            if (error != null) {
                source.sendFailure(Component.literal("AxonOS Check: the check failed, see the server log."));
                return;
            }
            Set<String> ignored = CheckStorage.ignored();
            List<Finding> shown = findings.stream().filter(finding -> !finding.isIgnored(ignored)).toList();
            source.sendSuccess(() -> Component.literal("AxonOS Check: " + count(shown, Finding.Kind.UNOBTAINABLE) + " unobtainable items, "
                + count(shown, Finding.Kind.CLASH) + " clashing recipe groups, " + count(shown, Finding.Kind.BROKEN_EDIT)
                + " broken edits. Full list in config/axonos/check/report.txt"), false);
        }, source.getServer());
        return 1;
    }

    private static long count(List<Finding> findings, Finding.Kind kind) {
        return findings.stream().filter(finding -> finding.kind() == kind).count();
    }
}
