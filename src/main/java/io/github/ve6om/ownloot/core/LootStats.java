package io.github.ve6om.ownloot.core;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.HashMap;
import java.util.Map;

/**
 * Counters for /ownloot stats, reset when a server starts. Server thread only. The map has
 * one entry per loot table at most.
 */
public final class LootStats {
    private LootStats() {}

    private static final Map<ResourceKey<LootTable>, Integer> ROLLS = new HashMap<>();
    private static long totalRolls;
    private static long blockedBreaks;
    private static long confirmedBreaks;

    public static void rolled(ResourceKey<LootTable> table) {
        totalRolls++;
        ROLLS.merge(table, 1, Integer::sum);
    }

    public static void blockedBreak() {
        blockedBreaks++;
    }

    public static void confirmedBreak() {
        confirmedBreaks++;
    }

    public static long totalRolls() { return totalRolls; }
    public static long blockedBreaks() { return blockedBreaks; }
    public static long confirmedBreaks() { return confirmedBreaks; }

    public static Map<ResourceKey<LootTable>, Integer> rollsByTable() {
        return ROLLS;
    }

    public static void reset() {
        ROLLS.clear();
        totalRolls = blockedBreaks = confirmedBreaks = 0;
    }
}
