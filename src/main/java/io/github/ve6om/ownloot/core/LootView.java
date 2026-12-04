package io.github.ve6om.ownloot.core;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * One player's view of a loot container. Reads and writes go straight into that player's
 * entry in the owner's {@link PlayerLootStore}; open/close and validity are forwarded to the
 * real container so lids, sounds and "too far away" checks behave like vanilla.
 */
public final class LootView implements Container {
    private final Container owner;
    private final PlayerLootStore.Entry entry;

    public LootView(Container owner, PlayerLootStore.Entry entry) {
        this.owner = owner;
        this.entry = entry;
    }

    /** Position of the owning block entity, or null if it isn't a block. */
    @Nullable
    public BlockPos ownerPos() {
        return owner instanceof BlockEntity be ? be.getBlockPos() : null;
    }

    @Override
    public int getContainerSize() {
        return entry.items.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : entry.items) {
            if (!stack.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < entry.items.size() ? entry.items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ContainerHelper.removeItem(entry.items, slot, amount);
        if (!removed.isEmpty()) setChanged();
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack taken = ContainerHelper.takeItem(entry.items, slot);
        if (!taken.isEmpty()) setChanged();
        return taken;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= entry.items.size()) return;
        entry.items.set(slot, stack);
        stack.limitSize(getMaxStackSize(stack));
        setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return owner.getMaxStackSize();
    }

    @Override
    public void setChanged() {
        // Marks the chunk (or entity) dirty so the player's loot gets saved.
        owner.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return owner.stillValid(player);
    }

    //? if >=1.21.9 {
    /*@Override
    public void startOpen(net.minecraft.world.entity.ContainerUser user) {
        owner.startOpen(user);
    }

    @Override
    public void stopOpen(net.minecraft.world.entity.ContainerUser user) {
        owner.stopOpen(user);
    }
    *///?} else {
    @Override
    public void startOpen(Player player) {
        owner.startOpen(player);
    }

    @Override
    public void stopOpen(Player player) {
        owner.stopOpen(player);
    }
    //?}

    @Override
    public void clearContent() {
        entry.items.clear();
        setChanged();
    }
}
