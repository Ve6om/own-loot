package io.github.ve6om.ownloot.core;

import net.minecraft.nbt.NBTTagCompound;

import javax.annotation.Nullable;

/**
 * Some tile entities (plenty of modded containers) send their full save data to clients.
 * Clients don't need our part, and it would show who looted what.
 */
public final class SyncFilter {
    private SyncFilter() {}

    @Nullable
    public static NBTTagCompound strip(@Nullable NBTTagCompound tag) {
        if (tag == null || !tag.hasKey(PlayerLootStore.TAG)) return tag;
        NBTTagCompound copy = tag.copy();
        copy.removeTag(PlayerLootStore.TAG);
        return copy;
    }
}
