package it.axonos.stages.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import it.axonos.core.network.AxonNetwork;
import it.axonos.stages.model.StageDefinition;
import it.axonos.stages.network.StageSyncPayload;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;

import java.util.Collection;
import java.util.List;


public final class StagesCommand {

    private static final String ALL = "all";

    private static final SuggestionProvider<CommandSourceStack> PLAYERS = SuggestionProviders.serverOnly((server, context, builder) ->
        SuggestionContext.suggest(server.getPlayerList().getPlayerNamesArray(), builder));

    private static final SuggestionProvider<CommandSourceStack> STAGES = SuggestionProviders.serverOnly((server, context, builder) -> {
        builder.suggest(ALL);
        return SuggestionContext.suggest(ServerStages.stageIds(), builder);
    });

    private static final SuggestionProvider<CommandSourceStack> EDITABLE = SuggestionProviders.serverOnly((server, context, builder) ->
        SuggestionContext.suggest(ServerStages.stageIds(), builder));

    private StagesCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("axonos")
            .then(Commands.literal("stages")
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .executes(context -> openEditor(context, ""))
                .then(Commands.literal("edit")
                    .then(Commands.argument("stage", StringArgument.word()).suggests(EDITABLE)
                        .executes(context -> openEditor(context, StringArgument.getString(context, "stage")))))
                .then(Commands.literal("grant").then(players().then(stage().executes(context -> change(context, true)))))
                .then(Commands.literal("revoke").then(players().then(stage().executes(context -> change(context, false)))))
                .then(Commands.literal("list")
                    .executes(StagesCommand::listAll)
                    .then(players().executes(StagesCommand::listPlayers)))
                .then(Commands.literal("reload").executes(StagesCommand::reload))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, GameProfileArgument.Result> players() {
        return Commands.argument("players", GameProfileArgument.gameProfile()).suggests(PLAYERS);
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> stage() {
        return Commands.argument("stage", StringArgument.word()).suggests(STAGES);
    }

    private static int openEditor(CommandContext<CommandSourceStack> context, String focus) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (!AxonNetwork.canSendToPlayer(player, StageSyncPayload.TYPE)) {
            context.getSource().sendFailure(Component.literal("AxonOS Stages is not installed on your client."));
            return 0;
        }
        ServerStages.sync(player, true, focus);
        return 1;
    }

    private static int change(CommandContext<CommandSourceStack> context, boolean grant) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        String id = StringArgument.getString(context, "stage");
        StageDefinition single = ServerStages.index().stage(id);
        if (single == null && !id.equals(ALL)) {
            source.sendFailure(Component.literal("Unknown stage: " + id));
            return 0;
        }
        List<StageDefinition> stages = single != null ? List.of(single) : List.copyOf(ServerStages.index().stages());
        Collection<NameAndId> profiles = GameProfileArgument.getGameProfiles(context, "players");
        int changed = 0;
        for (NameAndId profile : profiles) {
            for (StageDefinition stage : stages) {
                if (grant ? ServerStages.grant(profile.id(), stage) : ServerStages.revoke(profile.id(), stage)) {
                    changed++;
                }
            }
        }
        if (changed == 0) {
            source.sendFailure(Component.literal(grant ? "Nothing changed: already unlocked." : "Nothing changed: not unlocked."));
            return 0;
        }
        String who = profiles.size() == 1 ? profiles.iterator().next().name() : profiles.size() + " players";
        String what = single != null ? single.displayName() + (single.global ? " (global)" : "") : "all stages";
        source.sendSuccess(() -> Component.literal((grant ? "Unlocked " : "Locked ") + what + " for " + who + "."), true);
        return changed;
    }

    private static int listAll(CommandContext<CommandSourceStack> context) {
        List<String> ids = ServerStages.stageIds();
        context.getSource().sendSuccess(() -> Component.literal(ids.isEmpty() ? "No stages yet. Create one with /axonos stages."
            : ids.size() + " stages: " + String.join(", ", ids)), false);
        return ids.size();
    }

    private static int listPlayers(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int total = 0;
        for (NameAndId profile : GameProfileArgument.getGameProfiles(context, "players")) {
            List<String> unlocked = ServerStages.unlocked(profile.id());
            total += unlocked.size();
            context.getSource().sendSuccess(() -> Component.literal(profile.name() + ": "
                + (unlocked.isEmpty() ? "no stages unlocked" : String.join(", ", unlocked))), false);
        }
        return total;
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        int count = ServerStages.reload();
        context.getSource().sendSuccess(() -> Component.literal("AxonOS Stages: " + count + " stages loaded."), true);
        return count;
    }
}
