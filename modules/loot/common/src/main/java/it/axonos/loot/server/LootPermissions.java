package it.axonos.loot.server;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;


public final class LootPermissions {

    public static final int LEVEL = 2;

    private LootPermissions() {
    }

    public static boolean canEdit(ServerPlayer player) {
        if (player.hasPermissions(LEVEL)) {
            return true;
        }
        return player.server.isSingleplayerOwner(player.getGameProfile()) && player.gameMode.getGameModeForPlayer() == GameType.CREATIVE;
    }

    public static boolean canEdit(CommandSourceStack source) {
        if (source.hasPermission(LEVEL)) {
            return true;
        }
        return source.getPlayer() != null && canEdit(source.getPlayer());
    }
}
