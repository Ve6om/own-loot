package io.github.ve6om.ownloot.core;

import io.github.ve6om.ownloot.mixin.EntityMinecartContainerAccessor;
import io.github.ve6om.ownloot.mixin.InventoryLargeChestAccessor;
import io.github.ve6om.ownloot.mixin.TileEntityLockableLootAccessor;
import net.minecraft.entity.item.EntityMinecartContainer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.InventoryLargeChest;
import net.minecraft.tileentity.TileEntityLockableLoot;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.ILockableContainer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootTable;

import java.util.Random;
import java.util.UUID;

/** Opening, rolling and refreshing per-player loot. Only runs when a player interacts. */
public final class LootService {
    private LootService() {}

    /**
     * Every vanilla container screen opens through EntityPlayerMP.displayGUIChest. When the
     * inventory being opened is a protected loot container (or a double chest with one), the
     * player gets their own copy in its place. Anything else is returned unchanged.
     */
    public static IInventory forPlayer(IInventory inventory, EntityPlayerMP player) {
        // Spectators can't open loot containers in vanilla; don't roll anything for them.
        if (player.isSpectator()) return inventory;
        if (inventory instanceof TileEntityLockableLoot) {
            TileEntityLockableLoot te = (TileEntityLockableLoot) inventory;
            return LootRules.isProtected(te) ? viewFor(te, player) : inventory;
        }
        if (inventory instanceof EntityMinecartContainer) {
            EntityMinecartContainer cart = (EntityMinecartContainer) inventory;
            return LootRules.isProtected(cart) ? viewFor(cart, player) : inventory;
        }
        if (inventory instanceof InventoryLargeChest) {
            InventoryLargeChestAccessor halves = (InventoryLargeChestAccessor) inventory;
            ILockableContainer upper = halves.ownloot$upper();
            ILockableContainer lower = halves.ownloot$lower();
            if (isProtectedHalf(upper) || isProtectedHalf(lower)) {
                return new InventoryLargeChest(halves.ownloot$name(), halfFor(upper, player), halfFor(lower, player));
            }
        }
        return inventory;
    }

    private static boolean isProtectedHalf(ILockableContainer half) {
        return half instanceof TileEntityLockableLoot && LootRules.isProtected((TileEntityLockableLoot) half);
    }

    /** Protected halves show the player's copy; an unprotected half shows the real chest, as in vanilla. */
    private static ILockableContainer halfFor(ILockableContainer half, EntityPlayerMP player) {
        if (isProtectedHalf(half)) return viewFor((TileEntityLockableLoot) half, player);
        if (half instanceof TileEntityLockableLoot) ((TileEntityLockableLoot) half).fillWithLoot(player);
        return half;
    }

    public static LootView viewFor(TileEntityLockableLoot te, EntityPlayerMP player) {
        PlayerLootStore store = ((LootHolder) te).ownloot$getOrCreateStore();
        PlayerLootStore.Entry entry = entryFor(store, te.getWorld(), te.getLootTable(),
                ((TileEntityLockableLootAccessor) te).ownloot$getLootTableSeed(), player, te.getSizeInventory());
        te.markDirty();
        return new LootView(te, entry, LootRules.menuKind(te));
    }

    public static LootView viewFor(EntityMinecartContainer cart, EntityPlayerMP player) {
        PlayerLootStore store = ((LootHolder) cart).ownloot$getOrCreateStore();
        PlayerLootStore.Entry entry = entryFor(store, cart.world, cart.getLootTable(),
                ((EntityMinecartContainerAccessor) cart).ownloot$getLootTableSeed(), player, cart.getSizeInventory());
        return new LootView(cart, entry, LootRules.menuKind(cart));
    }

    private static PlayerLootStore.Entry entryFor(PlayerLootStore store, World world, ResourceLocation table,
                                                  long seed, EntityPlayerMP player, int size) {
        UUID uuid = player.getUniqueID();
        PlayerLootStore.Entry entry = store.get(uuid);
        if (entry != null && entry.items.size() == size && !isDue(entry, world, world.getTotalWorldTime())) {
            return entry; // already looted and not due for a refresh: same copy as before
        }
        // First open, refresh due, or the container changed size (mod update): new roll.
        entry = store.create(uuid, size);
        entry.rolledAt = world.getTotalWorldTime();
        LootTable lootTable = world.getLootTableManager().getLootTableFromLocation(table);
        LootContext context = new LootContext.Builder((WorldServer) world)
                .withLuck(player.getLuck())
                .withPlayer(player)
                .build();
        // Roll into a scratch inventory, then copy, so the owner is only marked dirty once.
        InventoryBasic scratch = new InventoryBasic("", false, size);
        lootTable.fillInventory(scratch, new Random(rollSeed(world, seed, player, entry.rolledAt)), context);
        for (int i = 0; i < size; i++) {
            entry.items.set(i, scratch.getStackInSlot(i));
        }
        LootStats.rolled(table);
        return entry;
    }

    private static boolean isDue(PlayerLootStore.Entry entry, World world, long now) {
        long refresh = LootRules.refreshTicks(world);
        return refresh > 0 && now - entry.rolledAt >= refresh;
    }

    /** True when the player already has an up-to-date copy here (nothing new to collect). */
    public static boolean hasCurrentLoot(LootHolder holder, World world, UUID player) {
        PlayerLootStore store = holder.ownloot$store();
        if (store == null) return false;
        PlayerLootStore.Entry entry = store.get(player);
        return entry != null && !isDue(entry, world, world.getTotalWorldTime());
    }

    /** Ticks until this player's copy rerolls, -1 if it never does or they have none. */
    public static long ticksUntilRefresh(LootHolder holder, World world, UUID player) {
        PlayerLootStore store = holder.ownloot$store();
        PlayerLootStore.Entry entry = store == null ? null : store.get(player);
        long refresh = LootRules.refreshTicks(world);
        if (entry == null || refresh <= 0) return -1;
        return Math.max(0, entry.rolledAt + refresh - world.getTotalWorldTime());
    }

    /** A fresh random seed when the structure gave none; otherwise different per player and per roll. */
    private static long rollSeed(World world, long seed, EntityPlayerMP player, long rolledAt) {
        if (seed == 0L) return world.rand.nextLong();
        UUID id = player.getUniqueID();
        long h = seed ^ id.getMostSignificantBits() ^ Long.rotateLeft(id.getLeastSignificantBits(), 32) ^ (rolledAt * 0x9E3779B97F4A7C15L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }
}
