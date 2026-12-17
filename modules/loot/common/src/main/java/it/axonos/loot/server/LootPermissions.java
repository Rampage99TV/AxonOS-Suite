package it.axonos.loot.server;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.GameType;

 
public final class LootPermissions {

     
    public static final Permission LEVEL = Permissions.COMMANDS_GAMEMASTER;

    private LootPermissions() {
    }

    public static boolean canEdit(ServerPlayer player) {
        if (player.permissions().hasPermission(LEVEL)) {
            return true;
        }
        return player.level().getServer().isSingleplayerOwner(player.nameAndId()) && player.gameMode.getGameModeForPlayer() == GameType.CREATIVE;
    }

    public static boolean canEdit(CommandSourceStack source) {
        if (source.permissions().hasPermission(LEVEL)) {
            return true;
        }
        return source.getPlayer() != null && canEdit(source.getPlayer());
    }
}
