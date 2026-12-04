package io.github.ve6om.ownloot.core;

import io.github.ve6om.ownloot.OwnLoot;
import io.github.ve6om.ownloot.config.OwnLootConfig;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.item.EntityMinecartContainer;
import net.minecraft.entity.item.EntityMinecartHopper;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.tileentity.TileEntityLockableLoot;
import net.minecraft.tileentity.TileEntityShulkerBox;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

import javax.annotation.Nullable;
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

    private static final Map<Class<?>, MenuKind> KINDS = new ConcurrentHashMap<>();
    private static volatile Derived derived;

    /** Config-derived lookups, rebuilt after a reload. Dimensions are matched by name or id. */
    private static final class Derived {
        final Set<String> blockedDimensions = new HashSet<>();
        final Map<String, Long> refreshTicksByDimension = new HashMap<>();
        final Set<String> blockedTables = new HashSet<>();
        final Set<String> blockedTableNamespaces = new HashSet<>();
        long defaultRefreshTicks;
    }

    public static void invalidateCaches() {
        KINDS.clear();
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
        Derived d = new Derived();
        for (String id : c.dimensionBlacklist) d.blockedDimensions.add(dimensionKey(id));
        for (Map.Entry<String, Integer> e : c.refreshMinutesByDimension.entrySet()) {
            d.refreshTicksByDimension.put(dimensionKey(e.getKey()), Math.max(0, e.getValue()) * 1200L);
        }
        for (String id : c.lootTableBlacklist) {
            if (id.endsWith(":*")) d.blockedTableNamespaces.add(id.substring(0, id.length() - 2));
            else d.blockedTables.add(new ResourceLocation(id).toString());
        }
        d.defaultRefreshTicks = c.refreshMinutes * 1200L;
        return d;
    }

    /** "minecraft:the_nether" and "the_nether" mean the same dimension; numeric ids stay as they are. */
    private static String dimensionKey(String id) {
        return id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
    }

    private static String dimensionName(World world) {
        return world.provider.getDimensionType().getName();
    }

    private static String dimensionNumber(World world) {
        return Integer.toString(world.provider.getDimension());
    }

    /** Any per-player loot block. */
    public static boolean isProtectedBlock(@Nullable TileEntity te) {
        return te instanceof TileEntityLockableLoot && isProtected((TileEntityLockableLoot) te);
    }

    /**
     * True when this container still has an unrolled loot table and should hand out
     * per-player copies instead of filling itself.
     */
    public static boolean isProtected(TileEntityLockableLoot te) {
        ResourceLocation table = te.getLootTable();
        if (table == null) return false;
        World world = te.getWorld();
        if (world == null || world.isRemote) return false;
        if (!OwnLoot.config().enabled) return false;
        if (menuKind(te) == MenuKind.NONE) return false;
        return allowedIn(world, table);
    }

    public static boolean isProtected(EntityMinecartContainer cart) {
        ResourceLocation table = cart.getLootTable();
        if (table == null || cart.world.isRemote) return false;
        OwnLootConfig c = OwnLoot.config();
        if (!c.enabled || !c.minecarts) return false;
        if (menuKind(cart) == MenuKind.NONE) return false;
        return allowedIn(cart.world, table);
    }

    public static MenuKind menuKind(IInventory container) {
        MenuKind kind = KINDS.get(container.getClass());
        if (kind == null) {
            kind = computeKind(container);
            KINDS.put(container.getClass(), kind);
        }
        return kind;
    }

    private static MenuKind computeKind(IInventory container) {
        ResourceLocation id = container instanceof TileEntity
                ? TileEntity.getKey(((TileEntity) container).getClass())
                : EntityList.getKey((net.minecraft.entity.Entity) container);
        if (id == null || isBlacklisted(id)) return MenuKind.NONE;
        int size = container.getSizeInventory();
        if (container instanceof TileEntityShulkerBox) return MenuKind.SHULKER;
        if (container instanceof TileEntityDispenser) return size == 9 ? MenuKind.DISPENSER : MenuKind.NONE;
        if (container instanceof TileEntityHopper || container instanceof EntityMinecartHopper) {
            return size == 5 ? MenuKind.HOPPER : MenuKind.NONE;
        }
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

    private static boolean allowedIn(World world, ResourceLocation table) {
        Derived d = derived();
        if (!d.blockedDimensions.isEmpty()
                && (d.blockedDimensions.contains(dimensionName(world)) || d.blockedDimensions.contains(dimensionNumber(world)))) {
            return false;
        }
        if (!d.blockedTables.isEmpty() && d.blockedTables.contains(table.toString())) return false;
        return d.blockedTableNamespaces.isEmpty() || !d.blockedTableNamespaces.contains(table.getNamespace());
    }

    /** Ticks before a player's loot rerolls in this dimension; 0 means never. */
    public static long refreshTicks(World world) {
        Derived d = derived();
        if (!d.refreshTicksByDimension.isEmpty()) {
            Long perDim = d.refreshTicksByDimension.get(dimensionName(world));
            if (perDim == null) perDim = d.refreshTicksByDimension.get(dimensionNumber(world));
            if (perDim != null) return perDim;
        }
        return d.defaultRefreshTicks;
    }

    /**
     * Null when the player may destroy this loot source now; otherwise the message to show.
     * With confirmation on, the first sneak-break arms a confirmation for {@code target}
     * and a second one within the window goes through.
     *
     * @param target  a dimension + position string or an entity UUID, so a confirmation only counts for the same thing
     * @param copies  how many players already have their own loot here (shown in the warning)
     * @param what    "chest", "minecart", ... for the messages
     */
    @Nullable
    public static ITextComponent breakDenial(EntityPlayerMP player, Object target, int copies, String what) {
        OwnLootConfig c = OwnLoot.config();
        if (c.breakProtection == OwnLootConfig.BreakRule.ANYONE) return null;
        if (c.breakProtection == OwnLootConfig.BreakRule.OPS_ONLY && !player.canUseCommand(2, "")) {
            return colored("Only operators can break loot " + what + "s.", TextFormatting.RED);
        }
        if (!player.isSneaking()) {
            return colored("This " + what + " has separate loot for every player. Sneak while breaking to destroy it.",
                    TextFormatting.YELLOW);
        }
        if (c.breakConfirmSeconds <= 0) return null;
        BreakConfirmation pending = (BreakConfirmation) player;
        long now = player.world.getTotalWorldTime();
        if (pending.ownloot$confirms(target, now)) {
            // Keep it armed briefly so multi-hit breaks (minecarts) can finish.
            pending.ownloot$arm(target, now + 40);
            return null;
        }
        pending.ownloot$arm(target, now + c.breakConfirmSeconds * 20L);
        String others = copies == 0 ? "Nobody has looted it yet."
                : copies == 1 ? "1 player's own loot is inside." : copies + " players' own loot is inside.";
        return colored("Destroy this loot " + what + " for everyone? " + others
                + " Break it again within " + c.breakConfirmSeconds + "s to confirm.", TextFormatting.GOLD);
    }

    private static ITextComponent colored(String text, TextFormatting color) {
        ITextComponent component = new TextComponentString(text);
        component.getStyle().setColor(color);
        return component;
    }
}
