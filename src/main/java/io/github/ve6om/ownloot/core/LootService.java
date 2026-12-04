package io.github.ve6om.ownloot.core;

import io.github.ve6om.ownloot.mixin.BrushableBlockEntityAccessor;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Opening, rolling and refreshing per-player loot. Only runs when a player interacts. */
public final class LootService {
    private LootService() {}

    /** Called instead of the vanilla menu for a protected single block container. */
    @Nullable
    public static AbstractContainerMenu openBlock(RandomizableContainerBlockEntity be, int id, Inventory inventory, ServerPlayer player) {
        return buildMenu(LootRules.menuKind(be), id, inventory, viewFor(be, player));
    }

    /** Called instead of the vanilla menu for a protected minecart or boat. */
    @Nullable
    public static AbstractContainerMenu openEntity(ContainerEntity container, int id, Inventory inventory, ServerPlayer player) {
        PlayerLootStore store = ((LootHolder) container).ownloot$getOrCreateStore();
        PlayerLootStore.Entry entry = entryFor(store, container, container.level(), Compat.lootTable(container),
                Compat.lootTableSeed(container), ((Entity) container).position(), player, container.getContainerSize());
        return buildMenu(LootRules.menuKind(container), id, inventory, new LootView(container, entry));
    }

    public static LootView viewFor(RandomizableContainerBlockEntity be, ServerPlayer player) {
        PlayerLootStore store = ((LootHolder) be).ownloot$getOrCreateStore();
        PlayerLootStore.Entry entry = entryFor(store, be, be.getLevel(), be.getLootTable(), be.getLootTableSeed(),
                Vec3.atCenterOf(be.getBlockPos()), player, be.getContainerSize());
        return new LootView(be, entry);
    }

    @Nullable
    private static AbstractContainerMenu buildMenu(LootRules.MenuKind kind, int id, Inventory inventory, Container view) {
        return switch (kind) {
            case SHULKER -> new ShulkerBoxMenu(id, inventory, view);
            case DISPENSER -> new DispenserMenu(id, inventory, view);
            case HOPPER -> new HopperMenu(id, inventory, view);
            case CHEST -> {
                int rows = view.getContainerSize() / 9;
                MenuType<?> type = switch (rows) {
                    case 1 -> MenuType.GENERIC_9x1;
                    case 2 -> MenuType.GENERIC_9x2;
                    case 3 -> MenuType.GENERIC_9x3;
                    case 4 -> MenuType.GENERIC_9x4;
                    case 5 -> MenuType.GENERIC_9x5;
                    default -> MenuType.GENERIC_9x6;
                };
                yield new ChestMenu(type, id, inventory, view, rows);
            }
            case NONE -> null;
        };
    }

    /**
     * Menu provider for a double chest where at least one half is protected. Protected halves
     * show the player's copy; an unprotected half shows the real chest, as in vanilla.
     */
    public static MenuProvider doubleChestProvider(ChestBlockEntity first, ChestBlockEntity second) {
        return new MenuProvider() {
            @Override
            public Component getDisplayName() {
                if (first.hasCustomName()) return first.getDisplayName();
                return second.hasCustomName() ? second.getDisplayName() : Component.translatable("container.chestDouble");
            }

            @Nullable
            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
                if (!(player instanceof ServerPlayer serverPlayer) || !first.canOpen(player) || !second.canOpen(player)) {
                    return null;
                }
                return ChestMenu.sixRows(id, inventory, new CompoundContainer(halfFor(first, serverPlayer), halfFor(second, serverPlayer)));
            }
        };
    }

    private static Container halfFor(ChestBlockEntity chest, ServerPlayer player) {
        if (LootRules.isProtected(chest)) return viewFor(chest, player);
        chest.unpackLootTable(player);
        return chest;
    }

    /**
     * A player hit a protected pot. Drops their own roll the first time (and after each
     * refresh) and returns true; returns false if they already have their loot from it.
     * The pot itself stays for everyone else.
     */
    public static boolean lootPot(DecoratedPotBlockEntity pot, ServerPlayer player, boolean showShatter) {
        ServerLevel level = (ServerLevel) pot.getLevel();
        PlayerLootStore store = ((LootHolder) pot).ownloot$getOrCreateStore();
        if (hasUpToDate(store, level, player.getUUID(), 0)) return false;
        BlockPos pos = pot.getBlockPos();
        ObjectArrayList<ItemStack> drops = rollItems(level, pot.getLootTable(), pot.getLootTableSeed(), Vec3.atCenterOf(pos), player);
        store.create(player.getUUID(), 0).rolledAt = level.getGameTime();
        pot.setChanged();
        for (ItemStack stack : drops) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
        // Shatter effect for this player only (a hit already shows it client-side; arrows don't).
        if (showShatter) player.connection.send(new ClientboundLevelEventPacket(2001, pos, Block.getId(pot.getBlockState()), false));
        return true;
    }

    /**
     * Runs on every brush stroke instead of vanilla's one-time roll. The item in the block is
     * this player's own find, or nothing if they already dug theirs up. It only counts as
     * found once they finish brushing (see {@link #finishBrushing}), so walking away halfway
     * doesn't hand their item to the next player and leave them with nothing.
     *
     * @param brush the brush, passed to the loot table as the tool on 1.21.2+ like vanilla does
     */
    public static void rollBrushable(BrushableBlockEntity be, ServerPlayer player, @Nullable /*? if >=26.1 {*//*net.minecraft.world.item.ItemInstance*//*?} else {*/ItemStack/*?}*/ brush) {
        BrushableBlockEntityAccessor access = (BrushableBlockEntityAccessor) be;
        BrushFinder pending = (BrushFinder) be;
        UUID id = player.getUUID();
        if (id.equals(pending.ownloot$finder())) return; // still brushing out their own item

        // Anything left over is someone else's unfinished find. They never got it, so it
        // goes away and they roll again next time.
        access.ownloot$setItem(ItemStack.EMPTY);
        pending.ownloot$setFinder(null);

        ServerLevel level = (ServerLevel) be.getLevel();
        if (hasUpToDate(((LootHolder) be).ownloot$getOrCreateStore(), level, id, 0)) return;
        ObjectArrayList<ItemStack> items = rollItems(level, access.ownloot$getLootTable(), access.ownloot$getLootTableSeed(),
                Vec3.atCenterOf(be.getBlockPos()), player, brush);
        access.ownloot$setItem(items.isEmpty() ? ItemStack.EMPTY : items.get(0));
        pending.ownloot$setFinder(id);
        be.setChanged();
    }

    /** Brushing finished and the item dropped: now it counts as that player's find. */
    public static void finishBrushing(BrushableBlockEntity be) {
        BrushFinder pending = (BrushFinder) be;
        UUID finder = pending.ownloot$finder();
        if (finder == null) return;
        ((LootHolder) be).ownloot$getOrCreateStore().create(finder, 0).rolledAt = be.getLevel().getGameTime();
        pending.ownloot$setFinder(null);
        be.setChanged();
    }

    private static boolean hasUpToDate(PlayerLootStore store, Level level, UUID player, int size) {
        PlayerLootStore.Entry entry = store.get(player);
        return entry != null && entry.items.size() == size && !isDue(entry, level, level.getGameTime());
    }

    private static PlayerLootStore.Entry entryFor(PlayerLootStore store, Container owner, Level level, ResourceKey<LootTable> table,
                                                  long seed, Vec3 origin, ServerPlayer player, int size) {
        UUID uuid = player.getUUID();
        PlayerLootStore.Entry entry = store.get(uuid);
        if (entry != null && entry.items.size() == size && !isDue(entry, level, level.getGameTime())) {
            return entry; // already looted and not due for a refresh: same copy as before
        }
        // First open, refresh due, or the container changed size (mod update): new roll.
        entry = store.create(uuid, size);
        entry.rolledAt = level.getGameTime();
        LootTable lootTable = ((ServerLevel) level).getServer().reloadableRegistries().getLootTable(table);
        CriteriaTriggers.GENERATE_LOOT.trigger(player, table);
        // Fill a bare wrapper so the owner gets marked dirty once instead of once per slot.
        lootTable.fill(new RollTarget(entry), params((ServerLevel) level, origin, player, null), rollSeed(level, seed, player, entry.rolledAt));
        LootStats.rolled(table);
        owner.setChanged();
        return entry;
    }

    private static ObjectArrayList<ItemStack> rollItems(ServerLevel level, ResourceKey<LootTable> table, long seed, Vec3 origin, ServerPlayer player) {
        return rollItems(level, table, seed, origin, player, null);
    }

    private static ObjectArrayList<ItemStack> rollItems(ServerLevel level, ResourceKey<LootTable> table, long seed, Vec3 origin,
                                                        ServerPlayer player, @Nullable /*? if >=26.1 {*//*net.minecraft.world.item.ItemInstance*//*?} else {*/ItemStack/*?}*/ tool) {
        LootTable lootTable = level.getServer().reloadableRegistries().getLootTable(table);
        CriteriaTriggers.GENERATE_LOOT.trigger(player, table);
        LootStats.rolled(table);
        return lootTable.getRandomItems(params(level, origin, player, tool), rollSeed(level, seed, player, level.getGameTime()));
    }

    /** Same parameters vanilla uses, so loot tables (and mods' loot modifiers) see what they expect. */
    private static LootParams params(ServerLevel level, Vec3 origin, ServerPlayer player, @Nullable /*? if >=26.1 {*//*net.minecraft.world.item.ItemInstance*//*?} else {*/ItemStack/*?}*/ tool) {
        LootParams.Builder builder = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, origin)
                .withLuck(player.getLuck())
                .withParameter(LootContextParams.THIS_ENTITY, player);
        //? if >=1.21.2 {
        /*if (tool != null) return builder.withParameter(LootContextParams.TOOL, tool).create(LootContextParamSets.ARCHAEOLOGY);
        *///?}
        return builder.create(LootContextParamSets.CHEST);
    }

    private static boolean isDue(PlayerLootStore.Entry entry, Level level, long now) {
        long refresh = LootRules.refreshTicks(level);
        return refresh > 0 && now - entry.rolledAt >= refresh;
    }

    /** True when the player already has an up-to-date copy here (nothing new to collect). */
    public static boolean hasCurrentLoot(LootHolder holder, Level level, UUID player) {
        PlayerLootStore store = holder.ownloot$store();
        if (store == null) return false;
        PlayerLootStore.Entry entry = store.get(player);
        return entry != null && !isDue(entry, level, level.getGameTime());
    }

    /** Ticks until this player's copy rerolls, -1 if it never does or they have none. */
    public static long ticksUntilRefresh(LootHolder holder, Level level, UUID player) {
        PlayerLootStore store = holder.ownloot$store();
        PlayerLootStore.Entry entry = store == null ? null : store.get(player);
        long refresh = LootRules.refreshTicks(level);
        if (entry == null || refresh <= 0) return -1;
        return Math.max(0, entry.rolledAt + refresh - level.getGameTime());
    }

    /** Vanilla's seed when the structure gave none; otherwise different per player and per roll. */
    private static long rollSeed(Level level, long seed, ServerPlayer player, long rolledAt) {
        if (seed == 0L) return level.getRandom().nextLong();
        UUID id = player.getUUID();
        long h = seed ^ id.getMostSignificantBits() ^ Long.rotateLeft(id.getLeastSignificantBits(), 32) ^ (rolledAt * 0x9E3779B97F4A7C15L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    /** Bare container around an entry, only used while rolling. */
    private record RollTarget(PlayerLootStore.Entry entry) implements Container {
        @Override public int getContainerSize() { return entry.items.size(); }
        @Override public boolean isEmpty() { return entry.items.stream().allMatch(ItemStack::isEmpty); }
        @Override public ItemStack getItem(int slot) { return entry.items.get(slot); }
        @Override public ItemStack removeItem(int slot, int amount) { return ContainerHelper.removeItem(entry.items, slot, amount); }
        @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(entry.items, slot); }
        @Override public void setItem(int slot, ItemStack stack) { entry.items.set(slot, stack); }
        @Override public void setChanged() {}
        @Override public boolean stillValid(Player player) { return true; }
        @Override public void clearContent() { entry.items.clear(); }
    }
}
