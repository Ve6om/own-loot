package io.github.ve6om.ownloot.fabric;

//? if fabric {
import io.github.ve6om.ownloot.OwnLoot;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public class OwnLootFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        OwnLoot.init(FabricLoader.getInstance().getConfigDir());
    }
}
//?}
