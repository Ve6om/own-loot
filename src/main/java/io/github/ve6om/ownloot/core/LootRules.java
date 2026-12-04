package io.github.ve6om.ownloot.core;

import io.github.ve6om.ownloot.OwnLoot;
import io.github.ve6om.ownloot.config.OwnLootConfig;
import io.github.ve6om.ownloot.mixin.BrushableBlockEntityAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.entity.vehicle.MinecartHopper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Decides which loot sources are per-player. Everything here is on hot paths (hoppers,
 * explosions, item reads), so each check is a field read or a cached map lookup.
 */
public final class LootRules {
    private LootRules() {}

    /** Which vanilla screen a player's copy is shown in. */
    public enum MenuKind { NONE, CHEST, SHULKER, DISPENSER, HOPPER }

    private static final Map<BlockEntityType<?>, MenuKind> BLOCK_ENTITY_KINDS = new ConcurrentHashMap<>();
    private static final Map<EntityType<?>, MenuKind> ENTITY_KINDS = new ConcurrentHashMap<>();
    private static final Map<BlockEntityType<?>, Boolean> BLOCKED_TYPES = new ConcurrentHashMap<>();
    private static volatile Derived derived;

    /** Config-derived lookups, rebuilt after a reload. */
    private record Derived(
            Set<ResourceKey<Level>> blockedDimensions,
            Map<ResourceKey<Level>, Long> refreshTicksByDimension,
            long defaultRefreshTicks,
            Set<ResourceLocation> blockedTables,
            Set<String> blockedTableNamespaces
    ) {}

    public static void invalidateCaches() {
        BLOCK_ENTITY_KINDS.clear();
        ENTITY_KINDS.clear();
        BLOCKED_TYPES.clear();
        derived = null;
    }

    private static Derived derived() {
        Derived d = derived;
        if (d == null) {
            d = derive(OwnLoot.config());
            derived = d;
        }
        return d;
    }

    private static Derived derive(OwnLootConfig c) {
        Set<ResourceKey<Level>> dims = new HashSet<>();
        for (String id : c.dimensionBlacklist) {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl != null) dims.add(ResourceKey.create(Registries.DIMENSION, rl));
        }
        Map<ResourceKey<Level>, Long> refresh = new HashMap<>();
        for (Map.Entry<String, Integer> e : c.refreshMinutesByDimension.entrySet()) {
            ResourceLocation rl = ResourceLocation.tryParse(e.getKey());
            if (rl != null && e.getValue() != null) {
                refresh.put(ResourceKey.create(Registries.DIMENSION, rl), Math.max(0, e.getValue()) * 1200L);
            }
        }
        Set<ResourceLocation> tables = new HashSet<>();
        Set<String> tableNamespaces = new HashSet<>();
        for (String id : c.lootTableBlacklist) {
            if (id.endsWith(":*")) {
                tableNamespaces.add(id.substring(0, id.length() - 2));
            } else {
                ResourceLocation rl = ResourceLocation.tryParse(id);
                if (rl != null) tables.add(rl);
            }
        }
        return new Derived(Set.copyOf(dims), Map.copyOf(refresh), c.refreshMinutes * 1200L, Set.copyOf(tables), Set.copyOf(tableNamespaces));
    }

    /** Any per-player loot block: container, decorated pot or suspicious sand/gravel. */
    public static boolean isProtectedBlock(@Nullable BlockEntity be) {
        if (be instanceof RandomizableContainerBlockEntity container) return isProtected(container);
        if (be instanceof DecoratedPotBlockEntity pot) return isProtected(pot);
        if (be instanceof BrushableBlockEntity brushable) return isProtected(brushable);
        return false;
    }

    /** The loot table a per-player block still carries, or null. */
    @Nullable
    public static ResourceKey<LootTable> lootTableOf(@Nullable BlockEntity be) {
        if (be instanceof RandomizableContainerBlockEntity container) return container.getLootTable();
        if (be instanceof DecoratedPotBlockEntity pot) return pot.getLootTable();
        if (be instanceof BrushableBlockEntity brushable) return ((BrushableBlockEntityAccessor) brushable).ownloot$getLootTable();
        return null;
    }

    /**
     * True when this container still has an unrolled loot table and should hand out
     * per-player copies instead of filling itself.
     */
    public static boolean isProtected(RandomizableContainerBlockEntity be) {
        ResourceKey<LootTable> table = be.getLootTable();
        if (table == null) return false;
        Level level = be.getLevel();
        if (level == null || level.isClientSide()) return false;
        if (!OwnLoot.config().enabled) return false;
        if (menuKind(be) == MenuKind.NONE) return false;
        return allowedIn(level, table);
    }

    public static MenuKind menuKind(RandomizableContainerBlockEntity be) {
        MenuKind kind = BLOCK_ENTITY_KINDS.get(be.getType());
        if (kind == null) {
            kind = computeKind(be);
            BLOCK_ENTITY_KINDS.put(be.getType(), kind);
        }
        return kind;
    }

    private static MenuKind computeKind(RandomizableContainerBlockEntity be) {
        if (isBlockedType(be.getType())) return MenuKind.NONE;
        if (be instanceof CrafterBlockEntity) return MenuKind.NONE;
        if (be instanceof ShulkerBoxBlockEntity) return MenuKind.SHULKER;
        if (be instanceof DispenserBlockEntity) return be.getContainerSize() == 9 ? MenuKind.DISPENSER : MenuKind.NONE;
        if (be instanceof HopperBlockEntity) return be.getContainerSize() == 5 ? MenuKind.HOPPER : MenuKind.NONE;
        return chestKindForSize(be);
    }

    public static boolean isProtected(DecoratedPotBlockEntity pot) {
        ResourceKey<LootTable> table = pot.getLootTable();
        if (table == null) return false;
        Level level = pot.getLevel();
        if (level == null || level.isClientSide()) return false;
        OwnLootConfig c = OwnLoot.config();
        if (!c.enabled || !c.pots || isBlockedType(pot.getType())) return false;
        return allowedIn(level, table);
    }

    public static boolean isProtected(BrushableBlockEntity brushable) {
        ResourceKey<LootTable> table = ((BrushableBlockEntityAccessor) brushable).ownloot$getLootTable();
        if (table == null) return false;
        Level level = brushable.getLevel();
        if (level == null || level.isClientSide()) return false;
        OwnLootConfig c = OwnLoot.config();
        if (!c.enabled || !c.brushables || isBlockedType(brushable.getType())) return false;
        return allowedIn(level, table);
    }

    private static boolean isBlockedType(BlockEntityType<?> type) {
        Boolean blocked = BLOCKED_TYPES.get(type);
        if (blocked == null) {
            ResourceLocation id = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
            blocked = id == null || isBlacklisted(id);
            BLOCKED_TYPES.put(type, blocked);
        }
        return blocked;
    }

    public static boolean isProtected(ContainerEntity container) {
        ResourceKey<LootTable> table = Compat.lootTable(container);
        if (table == null) return false;
        Level level = container.level();
        if (level.isClientSide()) return false;
        OwnLootConfig c = OwnLoot.config();
        if (!c.enabled) return false;
        if (container instanceof AbstractMinecart ? !c.minecarts : !c.boats) return false;
        if (menuKind(container) == MenuKind.NONE) return false;
        return allowedIn(level, table);
    }

    public static MenuKind menuKind(ContainerEntity container) {
        EntityType<?> type = ((Entity) container).getType();
        MenuKind kind = ENTITY_KINDS.get(type);
        if (kind == null) {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (isBlacklisted(id)) kind = MenuKind.NONE;
            else if (container instanceof MinecartHopper) kind = container.getContainerSize() == 5 ? MenuKind.HOPPER : MenuKind.NONE;
            else kind = chestKindForSize(container);
            ENTITY_KINDS.put(type, kind);
        }
        return kind;
    }

    private static MenuKind chestKindForSize(Container container) {
        int size = container.getContainerSize();
        return size > 0 && size <= 54 && size % 9 == 0 ? MenuKind.CHEST : MenuKind.NONE;
    }

    private static boolean isBlacklisted(ResourceLocation id) {
        OwnLootConfig c = OwnLoot.config();
        if (c.vanillaContainersOnly && !"minecraft".equals(id.getNamespace())) return true;
        for (String entry : c.containerBlacklist) {
            if (entry.endsWith(":*") ? id.getNamespace().equals(entry.substring(0, entry.length() - 2)) : id.toString().equals(entry)) {
                return true;
            }
        }
        return false;
    }

    private static boolean allowedIn(Level level, ResourceKey<LootTable> table) {
        Derived d = derived();
        if (!d.blockedDimensions.isEmpty() && d.blockedDimensions.contains(level.dimension())) return false;
        if (!d.blockedTables.isEmpty() && d.blockedTables.contains(Compat.id(table))) return false;
        return d.blockedTableNamespaces.isEmpty() || !d.blockedTableNamespaces.contains(Compat.id(table).getNamespace());
    }

    /** Ticks before a player's loot rerolls in this dimension; 0 means never. */
    public static long refreshTicks(Level level) {
        Derived d = derived();
        Long perDim = d.refreshTicksByDimension.get(level.dimension());
        return perDim != null ? perDim : d.defaultRefreshTicks;
    }

    /**
     * Null when the player may destroy this loot source now; otherwise the message to show.
     * With confirmation on, the first sneak-break arms a confirmation for {@code target}
     * and a second one within the window goes through.
     *
     * @param target  a GlobalPos or entity UUID, so a confirmation only counts for the same thing
     * @param copies  how many players already have their own loot here (shown in the warning)
     * @param what    "chest", "pot", ... for the messages
     */
    @Nullable
    public static Component breakDenial(ServerPlayer player, Object target, int copies, String what) {
        OwnLootConfig c = OwnLoot.config();
        if (c.breakProtection == OwnLootConfig.BreakRule.ANYONE) return null;
        if (c.breakProtection == OwnLootConfig.BreakRule.OPS_ONLY && !Compat.isOp(player)) {
            return Component.literal("Only operators can break loot " + what + "s.").withStyle(ChatFormatting.RED);
        }
        if (!player.isShiftKeyDown()) {
            return Component.literal("This " + what + " has separate loot for every player. Sneak while breaking to destroy it.")
                    .withStyle(ChatFormatting.YELLOW);
        }
        if (c.breakConfirmSeconds <= 0) return null;
        BreakConfirmation pending = (BreakConfirmation) player;
        long now = player.level().getGameTime();
        if (pending.ownloot$confirms(target, now)) {
            // Keep it armed briefly so multi-hit breaks (minecarts) can finish.
            pending.ownloot$arm(target, now + 40);
            return null;
        }
        pending.ownloot$arm(target, now + c.breakConfirmSeconds * 20L);
        String others = copies == 0 ? "Nobody has looted it yet."
                : copies == 1 ? "1 player's own loot is inside." : copies + " players' own loot is inside.";
        return Component.literal("Destroy this loot " + what + " for everyone? " + others
                + " Break it again within " + c.breakConfirmSeconds + "s to confirm.").withStyle(ChatFormatting.GOLD);
    }
}
