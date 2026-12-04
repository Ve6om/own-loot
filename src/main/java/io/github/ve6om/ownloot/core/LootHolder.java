package io.github.ve6om.ownloot.core;

import javax.annotation.Nullable;

/**
 * Added by mixin to lootable tile entities and chest minecarts.
 * The store is only created on first use, so untouched containers carry nothing extra.
 */
public interface LootHolder {
    @Nullable
    PlayerLootStore ownloot$store();

    PlayerLootStore ownloot$getOrCreateStore();
}
