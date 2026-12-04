package io.github.ve6om.ownloot;

import io.github.ve6om.ownloot.config.OwnLootConfig;
import io.github.ve6om.ownloot.core.LootRules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/**
 * Loader-independent entry point. Everything the mod does happens through vanilla mixins,
 * so the loader entrypoints only need to hand over the config directory.
 */
public final class OwnLoot {
    public static final String MOD_ID = "ownloot";
    public static final String VERSION = /*$ mod_version*/ "0.1.0";
    public static final Logger LOGGER = LoggerFactory.getLogger("Own Loot");

    private static Path configFile;
    private static volatile OwnLootConfig config = new OwnLootConfig();

    private OwnLoot() {}

    public static void init(Path configDir) {
        configFile = configDir.resolve(MOD_ID + ".json");
        reloadConfig();
        LOGGER.info("Own Loot {} ready: per-player loot is {}", VERSION, config.enabled ? "on" : "off");
    }

    public static OwnLootConfig config() {
        return config;
    }

    /** Re-reads the config file and clears every cache derived from it. */
    public static void reloadConfig() {
        if (configFile != null) {
            config = OwnLootConfig.load(configFile);
        }
        LootRules.invalidateCaches();
    }
}
