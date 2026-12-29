package it.axonos.loot.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import it.axonos.loot.sim.LootSimulator;
import it.axonos.loot.sim.LootTableInspector;
import it.axonos.loot.sim.LootTableView;
import it.axonos.loot.sim.SimulatedDropResult;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

import java.util.List;
import java.util.Locale;

 
public final class LootCommand {

    private static final int MAX_LINES = 12;

     
    private static final SuggestionProvider<CommandSourceStack> TABLES = SuggestionProviders.serverOnly(
        (server, context, builder) -> SuggestionContext.suggestResource(LootTableInspector.tableIds(server), builder));

    private LootCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("axonos")
            .then(Commands.literal("loot")
                 
                 
                .executes(context -> open(context, ""))
                .then(Commands.literal("edit")
                    .then(Commands.argument("table", IdentifierArgument.id()).suggests(TABLES)
                        .executes(context -> open(context, IdentifierArgument.getId(context, "table").toString()))))
                .then(Commands.literal("inspect")
                    .then(Commands.argument("table", IdentifierArgument.id()).suggests(TABLES)
                        .executes(context -> allowed(context) ? inspect(context) : 0)))
                .then(Commands.literal("simulate")
                    .then(Commands.argument("table", IdentifierArgument.id()).suggests(TABLES)
                        .executes(context -> allowed(context) ? simulate(context, LootSimulator.SMALL) : 0)
                        .then(Commands.argument("iterations", IntegerArgument.integer(1, 10_000))
                            .executes(context -> allowed(context)
                                ? simulate(context, IntegerArgument.getInteger(context, "iterations")) : 0))))));
    }

     
    private static boolean allowed(CommandContext<CommandSourceStack> context) {
        if (LootPermissions.canEdit(context.getSource())) {
            return true;
        }
        context.getSource().sendFailure(Component.literal("You don't have permission to use the loot editor."));
        return false;
    }

    private static int open(CommandContext<CommandSourceStack> context, String focus) {
        if (!allowed(context)) {
            return 0;
        }
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) {
            context.getSource().sendFailure(Component.literal("The loot editor can only be opened by a player."));
            return 0;
        }
        return LootServerHandler.openEditor(player, focus) ? 1 : 0;
    }

    private static int inspect(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        Identifier id = IdentifierArgument.getId(context, "table");
        if (!LootTableInspector.tableIds(source.getServer()).contains(id)) {
            source.sendFailure(Component.literal("Unknown loot table " + id));
            return 0;
        }
        LootTableView view = LootTableInspector.inspect(source.getServer(), id);
        source.sendSuccess(() -> Component.literal(id + " [" + view.category() + "] - " + view.pools().size() + " pool(s)")
            .withStyle(ChatFormatting.GREEN), false);
        int lines = 0;
        for (int p = 0; p < view.pools().size(); p++) {
            LootTableView.Pool pool = view.pools().get(p);
            String header = String.format(Locale.ROOT, " Pool %d: rolls %d-%d%s%s", p + 1, pool.rollsMin(), pool.rollsMax(),
                pool.chance() < 1 ? String.format(Locale.ROOT, ", chance %.0f%%", pool.chance() * 100) : "",
                pool.custom() ? " (custom conditions kept)" : "");
            source.sendSuccess(() -> Component.literal(header).withStyle(ChatFormatting.GRAY), false);
            for (LootTableView.Entry entry : pool.entries()) {
                if (++lines > MAX_LINES) {
                    source.sendSuccess(() -> Component.literal("  ...").withStyle(ChatFormatting.DARK_GRAY), false);
                    return 1;
                }
                String line = String.format(Locale.ROOT, "  %s%s w%d (%.1f%%) x%d-%d%s", entry.kind() == LootTableView.Kind.TAG ? "#" : "",
                    entry.id(), entry.weight(), entry.percentOf(pool), entry.countMin(), entry.countMax(),
                    entry.custom() ? " [custom, preserved]" : "");
                source.sendSuccess(() -> Component.literal(line), false);
            }
        }
        return 1;
    }

    private static int simulate(CommandContext<CommandSourceStack> context, int iterations) {
        CommandSourceStack source = context.getSource();
        Identifier id = IdentifierArgument.getId(context, "table");
        if (!LootTableInspector.tableIds(source.getServer()).contains(id)) {
            source.sendFailure(Component.literal("Unknown loot table " + id));
            return 0;
        }
        LootTableView view = LootTableInspector.inspect(source.getServer(), id);
        List<SimulatedDropResult> results = LootSimulator.simulate(view, iterations, RandomSource.create());
        source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT, "%s - %d simulated rolls", id, iterations))
            .withStyle(ChatFormatting.GREEN), false);
        if (results.isEmpty()) {
            source.sendSuccess(() -> Component.literal(" No drops").withStyle(ChatFormatting.GRAY), false);
        }
        for (int i = 0; i < Math.min(MAX_LINES, results.size()); i++) {
            SimulatedDropResult row = results.get(i);
            String line = String.format(Locale.ROOT, " %dx %s - hit %.1f%%, avg %.2f", row.total(), row.id(), row.hitPercent(), row.averagePer());
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return results.size();
    }
}
