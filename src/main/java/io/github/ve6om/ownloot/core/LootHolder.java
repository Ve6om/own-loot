package io.github.ve6om.ownloot.core;

import org.jetbrains.annotations.Nullable;

/**
 * Added by mixin to lootable block entities, pots, suspicious blocks, minecarts and boats.
 * The store is only created on first use, so untouched containers carry nothing extra.
 */
public interface LootHolder {
    @Nullable
    PlayerLootStore ownloot$store();

    PlayerLootStore ownloot$getOrCreateStore();
}
