package io.github.ve6om.ownloot.core;

import io.github.ve6om.ownloot.OwnLoot;
import io.github.ve6om.ownloot.config.OwnLootConfig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityLockableLoot;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * Shows a few particles, to one player only, above loot containers they haven't looted yet
 * (or whose loot has refreshed). Each player is checked once per interval, spread across
 * ticks, and only already-loaded chunks around them are looked at.
 */
public final class LootIndicator {
    private LootIndicator() {}

    private static String cachedParticleId;
    @Nullable
    private static EnumParticleTypes cachedParticle;

    public static void tick(MinecraftServer server) {
        OwnLootConfig config = OwnLoot.config();
        if (!config.enabled || !config.indicator.enabled) return;
        OwnLootConfig.Indicator ind = config.indicator;
        EnumParticleTypes particle = particle(ind.particle);
        if (particle == null) return;

        int interval = ind.intervalTicks;
        int tick = server.getTickCounter();
        List<EntityPlayerMP> players = server.getPlayerList().getPlayers();
        for (int i = 0; i < players.size(); i++) {
            EntityPlayerMP player = players.get(i);
            // Spread players over the interval instead of checking everyone on one tick.
            if (Math.floorMod(tick + player.getEntityId(), interval) != 0) continue;
            if (player.isSpectator()) continue;
            show(player, particle, ind);
        }
    }

    private static void show(EntityPlayerMP player, EnumParticleTypes particle, OwnLootConfig.Indicator ind) {
        WorldServer world = player.getServerWorld();
        BlockPos center = player.getPosition();
        int radius = ind.radius;
        double radiusSq = (double) radius * radius;
        int minCx = (center.getX() - radius) >> 4, maxCx = (center.getX() + radius) >> 4;
        int minCz = (center.getZ() - radius) >> 4, maxCz = (center.getZ() + radius) >> 4;

        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                Chunk chunk = world.getChunkProvider().getLoadedChunk(cx, cz);
                if (chunk == null) continue;
                for (TileEntity te : chunk.getTileEntityMap().values()) {
                    if (!(te instanceof TileEntityLockableLoot) || ((TileEntityLockableLoot) te).getLootTable() == null) continue;
                    BlockPos pos = te.getPos();
                    if (pos.distanceSq(center) > radiusSq) continue;
                    if (!LootRules.isProtectedBlock(te)) continue;
                    if (LootService.hasCurrentLoot((LootHolder) te, world, player.getUniqueID())) continue;
                    world.spawnParticle(player, particle, false, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                            ind.count, 0.25, 0.1, 0.25, 0.0);
                }
            }
        }
    }

    @Nullable
    private static EnumParticleTypes particle(String id) {
        if (!id.equals(cachedParticleId)) {
            cachedParticleId = id;
            cachedParticle = EnumParticleTypes.getByName(id);
            if (cachedParticle == null) cachedParticle = EnumParticleTypes.getByName(fromModernId(id));
            if (cachedParticle == null) {
                OwnLoot.LOGGER.warn("Indicator particle '{}' doesn't exist in 1.12; indicator disabled", id);
            }
        }
        return cachedParticle;
    }

    /** "minecraft:happy_villager" (the 1.13+ id) becomes "happyVillager", its 1.12 name. */
    private static String fromModernId(String id) {
        String path = id.substring(id.indexOf(':') + 1).toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder(path.length());
        boolean upper = false;
        for (char ch : path.toCharArray()) {
            if (ch == '_') {
                upper = true;
            } else {
                sb.append(upper ? Character.toUpperCase(ch) : ch);
                upper = false;
            }
        }
        return sb.toString();
    }
}
