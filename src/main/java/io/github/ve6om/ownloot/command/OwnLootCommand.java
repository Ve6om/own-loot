package io.github.ve6om.ownloot.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import io.github.ve6om.ownloot.OwnLoot;
import io.github.ve6om.ownloot.core.Compat;
import io.github.ve6om.ownloot.core.LootHolder;
import io.github.ve6om.ownloot.core.LootRules;
import io.github.ve6om.ownloot.core.LootService;
import io.github.ve6om.ownloot.core.LootStats;
import io.github.ve6om.ownloot.core.PlayerLootStore;
import io.github.ve6om.ownloot.mixin.ChunkMapAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * /ownloot info [pos]            what a loot block is doing, and your own status
 * /ownloot reset [pos] [players] forget per-player loot so it rerolls on next open
 * /ownloot stats                 loaded loot and counters since server start
 * /ownloot reload                reread config/ownloot.json
 */
public final class OwnLootCommand {
    private static final SimpleCommandExceptionType NOT_LOOT =
            new SimpleCommandExceptionType(Component.literal("That isn't a container, pot or suspicious block."));
    private static final SimpleCommandExceptionType NO_TARGET =
            new SimpleCommandExceptionType(Component.literal("Look at a loot block or give its position."));

    private OwnLootCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(OwnLoot.MOD_ID)
                //? if >=1.21.11 {
                /*.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                *///?} else
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("info")
                        .executes(ctx -> info(ctx, lookedAt(ctx)))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(ctx -> info(ctx, BlockPosArgument.getLoadedBlockPos(ctx, "pos")))))
                .then(Commands.literal("reset")
                        .executes(ctx -> reset(ctx, lookedAt(ctx), null))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(ctx -> reset(ctx, BlockPosArgument.getLoadedBlockPos(ctx, "pos"), null))
                                .then(Commands.argument("players", GameProfileArgument.gameProfile())
                                        .executes(ctx -> reset(ctx, BlockPosArgument.getLoadedBlockPos(ctx, "pos"),
                                                GameProfileArgument.getGameProfiles(ctx, "players"))))))
                .then(Commands.literal("stats").executes(OwnLootCommand::stats))
                .then(Commands.literal("reload")
                        .executes(ctx -> {
                            OwnLoot.reloadConfig();
                            ctx.getSource().sendSuccess(() -> Component.literal("Own Loot config reloaded."), true);
                            return 1;
                        })));
    }

    private static BlockPos lookedAt(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(8.0));
        BlockHitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) throw NO_TARGET.create();
        return hit.getBlockPos();
    }

    private static BlockEntity lootBlock(ServerLevel level, BlockPos pos) throws CommandSyntaxException {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof LootHolder) return be;
        throw NOT_LOOT.create();
    }

    private static int info(CommandContext<CommandSourceStack> ctx, BlockPos pos) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        BlockEntity be = lootBlock(level, pos);
        PlayerLootStore store = ((LootHolder) be).ownloot$store();
        int players = store == null ? 0 : store.size();
        ResourceKey<LootTable> table = LootRules.lootTableOf(be);

        StringBuilder sb = new StringBuilder();
        sb.append("Loot block at ").append(pos.toShortString()).append('\n');
        sb.append(" loot table: ").append(table == null ? "none (already rolled or never had one)" : Compat.id(table)).append('\n');
        sb.append(" per-player: ").append(LootRules.isProtectedBlock(be) ? "yes" : "no").append('\n');
        sb.append(" players with their own loot: ").append(players);
        long refresh = LootRules.refreshTicks(level);
        sb.append('\n').append(" refresh: ").append(refresh > 0 ? (refresh / 1200) + " min" : "never");
        ServerPlayer self = source.getPlayer();
        if (self != null && store != null && store.get(self.getUUID()) != null) {
            long left = LootService.ticksUntilRefresh((LootHolder) be, level, self.getUUID());
            sb.append('\n').append(" you: looted").append(left >= 0 ? ", rerolls in " + (left / 20) + "s" : "");
        }
        String text = sb.toString();
        source.sendSuccess(() -> Component.literal(text), false);
        return players;
    }

    private static int reset(CommandContext<CommandSourceStack> ctx, BlockPos pos, Collection</*? if >=1.21.11 {*//*net.minecraft.server.players.NameAndId*//*?} else {*/GameProfile/*?}*/> profiles) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        BlockEntity be = lootBlock(source.getLevel(), pos);
        PlayerLootStore store = ((LootHolder) be).ownloot$store();
        int removed = 0;
        if (store != null) {
            if (profiles == null) {
                removed = store.size();
                store.clear();
            } else {
                for (var profile : profiles) {
                    if (store.remove(profile./*? if >=1.21.11 {*//*id()*//*?} else {*/getId()/*?}*/)) removed++;
                }
            }
            be.setChanged();
        }
        int count = removed;
        source.sendSuccess(() -> Component.literal("Cleared loot for " + count + " player" + (count == 1 ? "" : "s") + " at " + pos.toShortString()), true);
        return count;
    }

    /** Walks loaded chunks once, on demand. Nothing is tracked in the background for this. */
    private static int stats(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        int blocks = 0, entities = 0, copies = 0;
        Set<UUID> looters = new HashSet<>();
        for (ServerLevel level : source.getServer().getAllLevels()) {
            for (ChunkHolder holder : ((ChunkMapAccessor) level.getChunkSource().chunkMap).ownloot$visibleChunks().values()) {
                LevelChunk chunk = holder.getTickingChunk();
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (!(be instanceof LootHolder holderBe) || !LootRules.isProtectedBlock(be)) continue;
                    blocks++;
                    PlayerLootStore store = holderBe.ownloot$store();
                    if (store != null) {
                        copies += store.size();
                        looters.addAll(store.players());
                    }
                }
            }
            for (Entity entity : level.getAllEntities()) {
                if (!(entity instanceof ContainerEntity container) || !LootRules.isProtected(container)) continue;
                entities++;
                PlayerLootStore store = ((LootHolder) entity).ownloot$store();
                if (store != null) {
                    copies += store.size();
                    looters.addAll(store.players());
                }
            }
        }

        List<Map.Entry<ResourceKey<LootTable>, Integer>> top = new ArrayList<>(LootStats.rollsByTable().entrySet());
        top.sort(Map.Entry.<ResourceKey<LootTable>, Integer>comparingByValue().reversed());

        StringBuilder sb = new StringBuilder("Own Loot stats\n");
        sb.append(" loaded now: ").append(blocks).append(" loot blocks, ").append(entities).append(" loot minecarts/boats\n");
        sb.append("   ").append(copies).append(" player copies held by ").append(looters.size()).append(" players\n");
        sb.append(" since server start: ").append(LootStats.totalRolls()).append(" rolls, ")
                .append(LootStats.blockedBreaks()).append(" breaks blocked, ")
                .append(LootStats.confirmedBreaks()).append(" loot blocks destroyed");
        for (int i = 0; i < Math.min(5, top.size()); i++) {
            sb.append("\n   ").append(top.get(i).getValue()).append("x ").append(Compat.id(top.get(i).getKey()));
        }
        String text = sb.toString();
        source.sendSuccess(() -> Component.literal(text).withStyle(ChatFormatting.GRAY), false);
        return blocks + entities;
    }
}
