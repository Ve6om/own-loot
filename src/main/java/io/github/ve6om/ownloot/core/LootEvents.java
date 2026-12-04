package io.github.ve6om.ownloot.core;

import io.github.ve6om.ownloot.OwnLoot;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityMinecartContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityLockableLoot;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Break protection, explosion protection and the indicator tick, through Forge's own events. */
public final class LootEvents {
    /**
     * Forge resends the block and its tile entity to the player when a break is cancelled,
     * so the container just pops back. Fake players (quarries, tree fellers) never sneak,
     * which means machines can't break loot containers unless breakProtection is ANYONE.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onBreak(BlockEvent.BreakEvent event) {
        World world = event.getWorld();
        if (world.isRemote) return;
        TileEntity te = world.getTileEntity(event.getPos());
        if (!LootRules.isProtectedBlock(te)) return;
        EntityPlayer player = event.getPlayer();
        if (!(player instanceof EntityPlayerMP)) return;

        PlayerLootStore store = ((LootHolder) te).ownloot$store();
        int copies = store == null ? 0 : store.size();
        BlockPos pos = event.getPos();
        String target = world.provider.getDimension() + "@" + pos.toLong();
        ITextComponent denial = LootRules.breakDenial((EntityPlayerMP) player, target, copies, "container");
        if (denial != null) {
            player.sendStatusMessage(denial, true);
            LootStats.blockedBreak();
            event.setCanceled(true);
        }
    }

    /**
     * The break went through. Wipes the loot table first, otherwise a block that keeps its
     * loot table as an item (shulker boxes) could be picked up and placed again for new rolls.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onBreakConfirmed(BlockEvent.BreakEvent event) {
        World world = event.getWorld();
        if (world.isRemote) return;
        TileEntity te = world.getTileEntity(event.getPos());
        if (!LootRules.isProtectedBlock(te)) return;
        ((TileEntityLockableLoot) te).setLootTable(null, 0L);
        PlayerLootStore store = ((LootHolder) te).ownloot$store();
        if (store != null) store.clear();
        LootStats.confirmedBreak();
    }

    @SubscribeEvent
    public void onExplosion(ExplosionEvent.Detonate event) {
        World world = event.getWorld();
        if (world.isRemote || !OwnLoot.config().explosionProof) return;
        event.getAffectedBlocks().removeIf(pos -> {
            // Most blocks have no tile entity; skip them before any lookup.
            IBlockState state = world.getBlockState(pos);
            return state.getBlock().hasTileEntity(state) && LootRules.isProtectedBlock(world.getTileEntity(pos));
        });
        event.getAffectedEntities().removeIf(entity -> entity instanceof EntityMinecartContainer
                && LootRules.isProtected((EntityMinecartContainer) entity));
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            LootIndicator.tick(FMLCommonHandler.instance().getMinecraftServerInstance());
        }
    }
}
