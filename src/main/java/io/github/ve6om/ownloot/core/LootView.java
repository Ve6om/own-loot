package io.github.ve6om.ownloot.core;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.ContainerDispenser;
import net.minecraft.inventory.ContainerHopper;
import net.minecraft.inventory.ContainerShulkerBox;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.ILockableContainer;
import net.minecraft.world.LockCode;
import net.minecraft.world.storage.loot.ILootContainer;

/**
 * One player's view of a loot container. Reads and writes go straight into that player's
 * entry in the owner's {@link PlayerLootStore}; open/close, locks, names and "too far away"
 * checks are forwarded to the real container so everything behaves like vanilla.
 */
public final class LootView implements ILockableContainer, ILootContainer {
    private final ILockableContainer owner;
    private final PlayerLootStore.Entry entry;
    private final LootRules.MenuKind kind;

    public LootView(ILockableContainer owner, PlayerLootStore.Entry entry, LootRules.MenuKind kind) {
        this.owner = owner;
        this.entry = entry;
        this.kind = kind;
    }

    public ILockableContainer owner() {
        return owner;
    }

    @Override
    public Container createContainer(InventoryPlayer playerInventory, EntityPlayer player) {
        switch (kind) {
            case SHULKER:
                return new ContainerShulkerBox(playerInventory, this, player);
            case DISPENSER:
                return new ContainerDispenser(playerInventory, this);
            case HOPPER:
                return new ContainerHopper(playerInventory, this, player);
            default:
                return new ContainerChest(playerInventory, this, player);
        }
    }

    @Override
    public String getGuiID() {
        switch (kind) {
            case SHULKER:
                return "minecraft:shulker_box";
            case DISPENSER:
                // Droppers share the dispenser screen but have their own title.
                return owner instanceof TileEntityDispenser ? owner.getGuiID() : "minecraft:dispenser";
            case HOPPER:
                return "minecraft:hopper";
            default:
                return "minecraft:chest";
        }
    }

    @Override
    public ResourceLocation getLootTable() {
        return ((ILootContainer) owner).getLootTable();
    }

    @Override
    public int getSizeInventory() {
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
    public ItemStack getStackInSlot(int index) {
        return index >= 0 && index < entry.items.size() ? entry.items.get(index) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack decrStackSize(int index, int count) {
        ItemStack removed = ItemStackHelper.getAndSplit(entry.items, index, count);
        if (!removed.isEmpty()) markDirty();
        return removed;
    }

    @Override
    public ItemStack removeStackFromSlot(int index) {
        ItemStack taken = ItemStackHelper.getAndRemove(entry.items, index);
        if (!taken.isEmpty()) markDirty();
        return taken;
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        if (index < 0 || index >= entry.items.size()) return;
        entry.items.set(index, stack);
        if (stack.getCount() > getInventoryStackLimit()) stack.setCount(getInventoryStackLimit());
        markDirty();
    }

    @Override
    public int getInventoryStackLimit() {
        return owner.getInventoryStackLimit();
    }

    @Override
    public void markDirty() {
        // Marks the chunk dirty so the player's loot gets saved (minecarts save with their entity).
        owner.markDirty();
    }

    @Override
    public boolean isUsableByPlayer(EntityPlayer player) {
        return owner.isUsableByPlayer(player);
    }

    @Override
    public void openInventory(EntityPlayer player) {
        owner.openInventory(player);
    }

    @Override
    public void closeInventory(EntityPlayer player) {
        owner.closeInventory(player);
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        return true;
    }

    @Override
    public int getField(int id) {
        return 0;
    }

    @Override
    public void setField(int id, int value) {
    }

    @Override
    public int getFieldCount() {
        return 0;
    }

    @Override
    public void clear() {
        entry.items.clear();
        markDirty();
    }

    @Override
    public String getName() {
        return owner.getName();
    }

    @Override
    public boolean hasCustomName() {
        return owner.hasCustomName();
    }

    @Override
    public ITextComponent getDisplayName() {
        return owner.getDisplayName();
    }

    @Override
    public boolean isLocked() {
        return owner.isLocked();
    }

    @Override
    public void setLockCode(LockCode code) {
        owner.setLockCode(code);
    }

    @Override
    public LockCode getLockCode() {
        return owner.getLockCode();
    }
}
