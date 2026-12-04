package io.github.ve6om.ownloot.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;

/**
 * Small vanilla calls whose names or signatures changed between Minecraft versions.
 * Keeping them here means the rest of the code reads the same on every version.
 */
public final class Compat {
    private Compat() {}

    /** The id of a loot table key (location() was renamed identifier() in 1.21.11). */
    public static ResourceLocation id(ResourceKey<?> key) {
        //? if >=1.21.11 {
        /*return key.identifier();
        *///?} else
        return key.location();
    }

    /** Operator check at the gamemaster level (2), the level /ownloot itself needs. */
    public static boolean isOp(ServerPlayer player) {
        //? if >=1.21.11 {
        /*return player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
        *///?} else
        return player.hasPermissions(2);
    }

    /** A message above the hotbar. */
    public static void actionBar(ServerPlayer player, net.minecraft.network.chat.Component message) {
        //? if >=26.1 {
        /*player.sendOverlayMessage(message);
        *///?} else
        player.displayClientMessage(message, true);
    }
}
