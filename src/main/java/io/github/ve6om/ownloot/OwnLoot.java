package io.github.ve6om.ownloot;

import io.github.ve6om.ownloot.command.OwnLootCommand;
import io.github.ve6om.ownloot.config.OwnLootConfig;
import io.github.ve6om.ownloot.core.LootEvents;
import io.github.ve6om.ownloot.core.LootRules;
import io.github.ve6om.ownloot.core.LootStats;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.io.File;

/**
 * Forge entry point. The per-player loot itself lives in vanilla mixins (loaded early by
 * MixinBooter through {@link OwnLootLoadingPlugin}); this class only handles config,
 * events and the command.
 */
@Mod(modid = OwnLoot.MOD_ID, name = "Own Loot", version = OwnLoot.VERSION,
        acceptableRemoteVersions = "*", dependencies = "required-after:mixinbooter@[9.0,)")
public class OwnLoot {
    public static final String MOD_ID = "ownloot";
    public static final String VERSION = "0.1.0";
    public static final Logger LOGGER = LogManager.getLogger("Own Loot");

    private static File configFile;
    private static volatile OwnLootConfig config = new OwnLootConfig();

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        configFile = new File(event.getModConfigurationDirectory(), MOD_ID + ".json");
        reloadConfig();
        MinecraftForge.EVENT_BUS.register(new LootEvents());
        LOGGER.info("Own Loot {} ready: per-player loot is {}", VERSION, config.enabled ? "on" : "off");
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        // Singleplayer can start several servers in one game session; stats are per server.
        LootStats.reset();
        event.registerServerCommand(new OwnLootCommand());
    }

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        // Dev runs only (-Downloot.auditMixins=true). Loads every mixin target right away
        // so a broken hook shows up at startup, not the first time a player hits it.
        if (Boolean.getBoolean("ownloot.auditMixins")) {
            MixinEnvironment.getCurrentEnvironment().audit();
            LOGGER.info("Mixin audit finished: every mixin target loaded");
        }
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
