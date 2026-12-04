package io.github.ve6om.ownloot.core;

import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

/**
 * Some block entities (decorated pots, plenty of modded containers) send their full save
 * data to clients. Clients don't need our part, and it would show who looted what.
 */
public final class SyncFilter {
    private SyncFilter() {}

    @Nullable
    public static CompoundTag strip(@Nullable CompoundTag tag) {
        if (tag == null || !tag.contains(PlayerLootStore.TAG)) return tag;
        CompoundTag copy = tag.copy();
        copy.remove(PlayerLootStore.TAG);
        return copy;
    }
}
