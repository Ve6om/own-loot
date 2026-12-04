package io.github.ve6om.ownloot.command;

import com.mojang.authlib.GameProfile;
import io.github.ve6om.ownloot.OwnLoot;
import io.github.ve6om.ownloot.core.LootHolder;
import io.github.ve6om.ownloot.core.LootRules;
import io.github.ve6om.ownloot.core.LootService;
import io.github.ve6om.ownloot.core.LootStats;
import io.github.ve6om.ownloot.core.PlayerLootStore;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecartContainer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityLockableLoot;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.DimensionManager;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * /ownloot info [x y z]                 what a loot block is doing, and your own status
 * /ownloot reset [x y z] [players...]   forget per-player loot so it rerolls on next open
 * /ownloot stats                        loaded loot and counters since server start
 * /ownloot reload                       reread config/ownloot.json
 */
public final class OwnLootCommand extends CommandBase {
    private static final List<String> SUBCOMMANDS = Arrays.asList("info", "reset", "stats", "reload");

    @Override
    public String getName() {
        return OwnLoot.MOD_ID;
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/ownloot <info|reset|stats|reload> [x y z] [players...]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) throw new WrongUsageException(getUsage(sender));
        switch (args[0]) {
            case "info":
                info(sender, target(sender, args));
                break;
            case "reset":
                reset(server, sender, target(sender, args), args.length > 4 ? Arrays.copyOfRange(args, 4, args.length) : null);
                break;
            case "stats":
                stats(sender);
                break;
            case "reload":
                OwnLoot.reloadConfig();
                sender.sendMessage(new TextComponentString("Own Loot config reloaded."));
                break;
            default:
                throw new WrongUsageException(getUsage(sender));
        }
    }

    /** The position given after the subcommand, or the block the sender is looking at. */
    private static BlockPos target(ICommandSender sender, String[] args) throws CommandException {
        if (args.length >= 4) return parseBlockPos(sender, args, 1, false);
        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        Vec3d eye = new Vec3d(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        Vec3d end = eye.add(player.getLook(1.0F).scale(8.0));
        RayTraceResult hit = player.world.rayTraceBlocks(eye, end, false, false, true);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            throw new CommandException("Look at a loot block or give its position.");
        }
        return hit.getBlockPos();
    }

    private static TileEntityLockableLoot lootBlock(World world, BlockPos pos) throws CommandException {
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileEntityLockableLoot) return (TileEntityLockableLoot) te;
        throw new CommandException("That isn't a loot container.");
    }

    private static String describe(BlockPos pos) {
        return pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
    }

    private static void info(ICommandSender sender, BlockPos pos) throws CommandException {
        World world = sender.getEntityWorld();
        TileEntityLockableLoot te = lootBlock(world, pos);
        PlayerLootStore store = ((LootHolder) te).ownloot$store();
        int players = store == null ? 0 : store.size();
        ResourceLocation table = te.getLootTable();

        StringBuilder sb = new StringBuilder();
        sb.append("Loot block at ").append(describe(pos)).append('\n');
        sb.append(" loot table: ").append(table == null ? "none (already rolled or never had one)" : table).append('\n');
        sb.append(" per-player: ").append(LootRules.isProtected(te) ? "yes" : "no").append('\n');
        sb.append(" players with their own loot: ").append(players);
        long refresh = LootRules.refreshTicks(world);
        sb.append('\n').append(" refresh: ").append(refresh > 0 ? (refresh / 1200) + " min" : "never");
        Entity self = sender.getCommandSenderEntity();
        if (self instanceof EntityPlayerMP && store != null && store.get(self.getUniqueID()) != null) {
            long left = LootService.ticksUntilRefresh((LootHolder) te, world, self.getUniqueID());
            sb.append('\n').append(" you: looted").append(left >= 0 ? ", rerolls in " + (left / 20) + "s" : "");
        }
        sender.sendMessage(new TextComponentString(sb.toString()));
    }

    private static void reset(MinecraftServer server, ICommandSender sender, BlockPos pos, @Nullable String[] names) throws CommandException {
        TileEntityLockableLoot te = lootBlock(sender.getEntityWorld(), pos);
        PlayerLootStore store = ((LootHolder) te).ownloot$store();
        int removed = 0;
        if (store != null) {
            if (names == null) {
                removed = store.size();
                store.clear();
            } else {
                for (String name : names) {
                    GameProfile profile = server.getPlayerProfileCache().getGameProfileForUsername(name);
                    if (profile == null) throw new CommandException("Unknown player: " + name);
                    if (store.remove(profile.getId())) removed++;
                }
            }
            te.markDirty();
        }
        sender.sendMessage(new TextComponentString("Cleared loot for " + removed + " player" + (removed == 1 ? "" : "s") + " at " + describe(pos)));
    }

    /** Walks loaded chunks once, on demand. Nothing is tracked in the background for this. */
    private static void stats(ICommandSender sender) {
        int blocks = 0, carts = 0, copies = 0;
        Set<UUID> looters = new HashSet<>();
        for (WorldServer world : DimensionManager.getWorlds()) {
            for (Chunk chunk : world.getChunkProvider().getLoadedChunks()) {
                for (TileEntity te : chunk.getTileEntityMap().values()) {
                    if (!LootRules.isProtectedBlock(te)) continue;
                    blocks++;
                    PlayerLootStore store = ((LootHolder) te).ownloot$store();
                    if (store != null) {
                        copies += store.size();
                        looters.addAll(store.players());
                    }
                }
            }
            for (Entity entity : world.loadedEntityList) {
                if (!(entity instanceof EntityMinecartContainer) || !LootRules.isProtected((EntityMinecartContainer) entity)) continue;
                carts++;
                PlayerLootStore store = ((LootHolder) entity).ownloot$store();
                if (store != null) {
                    copies += store.size();
                    looters.addAll(store.players());
                }
            }
        }

        List<Map.Entry<ResourceLocation, Integer>> top = new ArrayList<>(LootStats.rollsByTable().entrySet());
        top.sort(Collections.reverseOrder(Map.Entry.<ResourceLocation, Integer>comparingByValue()));

        StringBuilder sb = new StringBuilder("Own Loot stats\n");
        sb.append(" loaded now: ").append(blocks).append(" loot blocks, ").append(carts).append(" loot minecarts\n");
        sb.append("   ").append(copies).append(" player copies held by ").append(looters.size()).append(" players\n");
        sb.append(" since server start: ").append(LootStats.totalRolls()).append(" rolls, ")
                .append(LootStats.blockedBreaks()).append(" breaks blocked, ")
                .append(LootStats.confirmedBreaks()).append(" loot blocks destroyed");
        for (int i = 0; i < Math.min(5, top.size()); i++) {
            sb.append("\n   ").append(top.get(i).getValue()).append("x ").append(top.get(i).getKey());
        }
        TextComponentString text = new TextComponentString(sb.toString());
        text.getStyle().setColor(TextFormatting.GRAY);
        sender.sendMessage(text);
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos targetPos) {
        if (args.length == 1) return getListOfStringsMatchingLastWord(args, SUBCOMMANDS);
        boolean takesPos = "info".equals(args[0]) || "reset".equals(args[0]);
        if (takesPos && args.length <= 4) return getTabCompletionCoordinate(args, 1, targetPos);
        if ("reset".equals(args[0])) return getListOfStringsMatchingLastWord(args, server.getOnlinePlayerNames());
        return Collections.emptyList();
    }
}
