package io.github.ve6om.ownloot.core;

import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.NonNullList;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Each player's own copy of one loot container. It's stored on the container itself
 * (tile entity or minecart) and saved with it, so there's no global file to manage and
 * nothing left over when the container is destroyed.
 */
public final class PlayerLootStore {
    public static final String TAG = "ownloot:players";

    private final Map<UUID, Entry> entries = new HashMap<>(4);

    public static final class Entry {
        public final NonNullList<ItemStack> items;
        /** World time of the last roll; drives refresh and the per-roll seed. */
        public long rolledAt;

        Entry(int size) {
            this.items = NonNullList.withSize(size, ItemStack.EMPTY);
        }
    }

    @Nullable
    public Entry get(UUID player) {
        return entries.get(player);
    }

    public Entry create(UUID player, int size) {
        Entry entry = new Entry(size);
        entries.put(player, entry);
        return entry;
    }

    public boolean remove(UUID player) {
        return entries.remove(player) != null;
    }

    public int size() {
        return entries.size();
    }

    public Set<UUID> players() {
        return entries.keySet();
    }

    public void clear() {
        entries.clear();
    }

    /**
     * Writes the store. With refresh on, copies that are already due get skipped since the
     * player would reroll on their next open anyway. Keeps old containers from piling up
     * data on servers that use refresh.
     */
    public void save(NBTTagCompound root, @Nullable World world) {
        long refresh = world == null ? 0 : LootRules.refreshTicks(world);
        long now = world == null ? 0 : world.getTotalWorldTime();
        NBTTagList list = new NBTTagList();
        for (Map.Entry<UUID, Entry> e : entries.entrySet()) {
            Entry entry = e.getValue();
            if (refresh > 0 && now - entry.rolledAt >= refresh) continue;
            NBTTagCompound tag = new NBTTagCompound();
            tag.setUniqueId("id", e.getKey());
            tag.setLong("t", entry.rolledAt);
            tag.setInteger("n", entry.items.size());
            // Only non-empty slots are written; an emptied copy costs a few bytes.
            ItemStackHelper.saveAllItems(tag, entry.items, false);
            list.appendTag(tag);
        }
        if (list.tagCount() > 0) root.setTag(TAG, list);
    }

    public void load(NBTTagCompound root) {
        entries.clear();
        NBTTagList list = root.getTagList(TAG, Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            if (!tag.hasUniqueId("id")) continue;
            int size = tag.getInteger("n");
            if (size <= 0 || size > 256) continue;
            Entry entry = new Entry(size);
            entry.rolledAt = tag.getLong("t");
            ItemStackHelper.loadAllItems(tag, entry.items);
            entries.put(tag.getUniqueId("id"), entry);
        }
    }
}
