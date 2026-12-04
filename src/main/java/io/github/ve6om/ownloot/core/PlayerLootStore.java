package io.github.ve6om.ownloot.core;

import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
//? if >=1.21.6 {
/*import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?} else {
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
//?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Each player's own copy of one loot container. It's stored on the container itself
 * (block entity or entity) and saved with it, so there's no global file to manage and
 * nothing left over when the container is destroyed.
 */
public final class PlayerLootStore {
    public static final String TAG = "ownloot:players";

    private final Map<UUID, Entry> entries = new HashMap<>(4);

    public static final class Entry {
        public final NonNullList<ItemStack> items;
        /** Game time of the last roll; drives refresh and the per-roll seed. */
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
    public void save(/*? if >=1.21.6 {*//*ValueOutput root*//*?} else {*/CompoundTag root, HolderLookup.Provider registries/*?}*/, @Nullable Level level) {
        if (entries.isEmpty()) return;
        long expiredBefore = Long.MIN_VALUE;
        if (level != null && !level.isClientSide()) {
            long refresh = LootRules.refreshTicks(level);
            if (refresh > 0) expiredBefore = level.getGameTime() - refresh;
        }
        //? if >=1.21.6 {
        /*ValueOutput.ValueOutputList list = null;
        for (Map.Entry<UUID, Entry> e : entries.entrySet()) {
            Entry entry = e.getValue();
            if (entry.rolledAt <= expiredBefore) continue;
            if (list == null) list = root.childrenList(TAG);
            ValueOutput out = list.addChild();
            out.store("id", UUIDUtil.CODEC, e.getKey());
            out.putLong("t", entry.rolledAt);
            out.putInt("n", entry.items.size());
            ContainerHelper.saveAllItems(out, entry.items, false);
        }
        *///?} else {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Entry> e : entries.entrySet()) {
            Entry entry = e.getValue();
            if (entry.rolledAt <= expiredBefore) continue;
            CompoundTag tag = new CompoundTag();
            tag.putUUID("id", e.getKey());
            tag.putLong("t", entry.rolledAt);
            tag.putInt("n", entry.items.size());
            // Only non-empty slots are written; an emptied copy costs a few bytes.
            ContainerHelper.saveAllItems(tag, entry.items, false, registries);
            list.add(tag);
        }
        if (!list.isEmpty()) root.put(TAG, list);
        //?}
    }

    /** Same layout on every Minecraft version, so upgraded worlds keep their loot. */
    //? if >=1.21.6 {
    /*public void load(ValueInput root) {
        entries.clear();
        for (ValueInput in : root.childrenListOrEmpty(TAG)) {
            UUID id = in.read("id", UUIDUtil.CODEC).orElse(null);
            int size = in.getIntOr("n", -1);
            if (id == null || size < 0 || size > 256) continue; // 0 = pots and suspicious blocks (no inventory)
            Entry entry = new Entry(size);
            entry.rolledAt = in.getLongOr("t", 0L);
            ContainerHelper.loadAllItems(in, entry.items);
            entries.put(id, entry);
        }
    }
    *///?} else {
    public void load(CompoundTag root, HolderLookup.Provider registries) {
        entries.clear();
        if (!root.contains(TAG, Tag.TAG_LIST)) return;
        ListTag list = root.getList(TAG, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            if (!tag.hasUUID("id")) continue;
            int size = tag.getInt("n");
            if (size < 0 || size > 256) continue; // 0 = pots and suspicious blocks (no inventory)
            Entry entry = new Entry(size);
            entry.rolledAt = tag.getLong("t");
            ContainerHelper.loadAllItems(tag, entry.items, registries);
            entries.put(tag.getUUID("id"), entry);
        }
    }
    //?}
}
