package io.github.ve6om.ownloot.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import io.github.ve6om.ownloot.OwnLoot;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Plain JSON config (config/ownloot.json). Unknown or missing fields fall back to defaults,
 * and the file is rewritten after loading so new options show up after an update.
 */
public final class OwnLootConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** Master switch. When false every container behaves exactly like vanilla. */
    public boolean enabled = true;

    /** Minutes before a player's loot in a container rerolls. 0 = never (one roll per player). */
    public int refreshMinutes = 0;

    /** Per-dimension override of refreshMinutes, e.g. {"minecraft:overworld": 120}. */
    public Map<String, Integer> refreshMinutesByDimension = new LinkedHashMap<>();

    /** Who may break a loot container: SNEAK (anyone, while sneaking), OPS_ONLY, or ANYONE. */
    public BreakRule breakProtection = BreakRule.SNEAK;

    /**
     * Seconds to confirm a break: the first sneak-break only warns (saying how many players'
     * loot is inside), a second one within this window really breaks it. 0 = no confirmation.
     */
    public int breakConfirmSeconds = 10;

    /** Loot containers resist explosions, so a creeper can't wipe everyone's loot. */
    public boolean explosionProof = true;

    /** Chest minecarts (mineshafts) get per-player loot too. */
    public boolean minecarts = true;

    /** Chest boats with a loot table get per-player loot too. */
    public boolean boats = true;

    /** Decorated pots (trial chambers): each player's hit drops their own loot; the pot stays. */
    public boolean pots = true;

    /** Suspicious sand/gravel: each player brushes out their own find; the block stays. */
    public boolean brushables = true;

    /** Only handle containers from the "minecraft" namespace. */
    public boolean vanillaContainersOnly = false;

    /** Block entity or entity type ids to leave alone, e.g. "somemod:crate". "somemod:*" matches a whole mod. */
    public List<String> containerBlacklist = new ArrayList<>(List.of("lootr:*"));

    /** Loot table ids to leave alone. "somemod:*" matches a whole namespace. */
    public List<String> lootTableBlacklist = new ArrayList<>();

    /** Dimension ids where loot stays vanilla (shared). */
    public List<String> dimensionBlacklist = new ArrayList<>();

    /** Particles shown only to players who haven't looted a nearby container yet. */
    public Indicator indicator = new Indicator();

    public enum BreakRule { SNEAK, OPS_ONLY, ANYONE }

    public static final class Indicator {
        public boolean enabled = true;
        /** How often each player is checked. Players are spread across ticks. */
        public int intervalTicks = 40;
        /** Block radius around the player. */
        public int radius = 16;
        public String particle = "minecraft:happy_villager";
        public int count = 3;
    }

    public static OwnLootConfig load(Path file) {
        OwnLootConfig config = null;
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                config = GSON.fromJson(reader, OwnLootConfig.class);
            } catch (IOException | JsonParseException e) {
                OwnLoot.LOGGER.error("Could not read {}, using defaults (the broken file is left untouched)", file, e);
                return sanitize(new OwnLootConfig());
            }
        }
        if (config == null) config = new OwnLootConfig();
        sanitize(config);
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file)) {
                GSON.toJson(config, writer);
            }
        } catch (IOException e) {
            OwnLoot.LOGGER.warn("Could not write {}", file, e);
        }
        return config;
    }

    private static OwnLootConfig sanitize(OwnLootConfig c) {
        if (c.refreshMinutesByDimension == null) c.refreshMinutesByDimension = new LinkedHashMap<>();
        if (c.breakProtection == null) c.breakProtection = BreakRule.SNEAK;
        if (c.containerBlacklist == null) c.containerBlacklist = new ArrayList<>();
        if (c.lootTableBlacklist == null) c.lootTableBlacklist = new ArrayList<>();
        if (c.dimensionBlacklist == null) c.dimensionBlacklist = new ArrayList<>();
        if (c.indicator == null) c.indicator = new Indicator();
        if (c.indicator.particle == null) c.indicator.particle = "minecraft:happy_villager";
        // A stray null in a hand-edited list would otherwise crash the first blacklist check.
        c.containerBlacklist.removeIf(java.util.Objects::isNull);
        c.lootTableBlacklist.removeIf(java.util.Objects::isNull);
        c.dimensionBlacklist.removeIf(java.util.Objects::isNull);
        c.refreshMinutesByDimension.values().removeIf(java.util.Objects::isNull);
        c.refreshMinutes = Math.max(0, c.refreshMinutes);
        c.breakConfirmSeconds = Math.max(0, Math.min(300, c.breakConfirmSeconds));
        c.indicator.intervalTicks = Math.max(1, c.indicator.intervalTicks);
        c.indicator.radius = Math.max(1, Math.min(64, c.indicator.radius));
        c.indicator.count = Math.max(1, Math.min(20, c.indicator.count));
        return c;
    }
}
