package io.github.ve6om.ownloot.core;

import io.github.ve6om.ownloot.OwnLoot;
import io.github.ve6om.ownloot.config.OwnLootConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.List;

/**
 * Shows a few particles, to one player only, above loot containers they haven't looted yet
 * (or whose loot has refreshed). Each player is checked once per interval, spread across
 * ticks, and only already-loaded chunks around them are looked at.
 */
public final class LootIndicator {
    private LootIndicator() {}

    private static String cachedParticleId;
    private static ParticleOptions cachedParticle;

    public static void tick(MinecraftServer server) {
        OwnLootConfig config = OwnLoot.config();
        if (!config.enabled || !config.indicator.enabled) return;
        OwnLootConfig.Indicator ind = config.indicator;
        ParticleOptions particle = particle(ind.particle);
        if (particle == null) return;

        int interval = ind.intervalTicks;
        int tick = server.getTickCount();
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        for (int i = 0; i < players.size(); i++) {
            ServerPlayer player = players.get(i);
            // Spread players over the interval instead of checking everyone on one tick.
            if (Math.floorMod(tick + player.getId(), interval) != 0) continue;
            if (player.isSpectator()) continue;
            show(player, particle, ind);
        }
    }

    private static void show(ServerPlayer player, ParticleOptions particle, OwnLootConfig.Indicator ind) {
        ServerLevel level = (ServerLevel) player.level();
        BlockPos center = player.blockPosition();
        int radius = ind.radius;
        long radiusSq = (long) radius * radius;
        int minCx = (center.getX() - radius) >> 4, maxCx = (center.getX() + radius) >> 4;
        int minCz = (center.getZ() - radius) >> 4, maxCz = (center.getZ() + radius) >> 4;

        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    // Containers and pots only: marking suspicious sand would give away hidden digs.
                    boolean candidate = be instanceof RandomizableContainerBlockEntity c ? c.getLootTable() != null
                            : be instanceof DecoratedPotBlockEntity p && p.getLootTable() != null;
                    if (!candidate) continue;
                    BlockPos pos = be.getBlockPos();
                    if (pos.distSqr(center) > radiusSq) continue;
                    if (!LootRules.isProtectedBlock(be)) continue;
                    if (LootService.hasCurrentLoot((LootHolder) be, level, player.getUUID())) continue;
                    Compat.particlesFor(level, player, particle, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                            ind.count, 0.25, 0.1, 0.25);
                }
            }
        }
    }

    private static ParticleOptions particle(String id) {
        if (!id.equals(cachedParticleId)) {
            cachedParticleId = id;
            ResourceLocation rl = ResourceLocation.tryParse(id);
            Object type = rl == null ? null : BuiltInRegistries.PARTICLE_TYPE./*? if >=1.21.2 {*//*getValue*//*?} else {*/get/*?}*/(rl);
            if (type instanceof SimpleParticleType simple) {
                cachedParticle = simple;
            } else {
                cachedParticle = null;
                OwnLoot.LOGGER.warn("Indicator particle '{}' is not a simple particle type; indicator disabled", id);
            }
        }
        return cachedParticle;
    }
}
