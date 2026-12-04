package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.core.Compat;
import io.github.ve6om.ownloot.core.LootHolder;
import io.github.ve6om.ownloot.core.LootRules;
import io.github.ve6om.ownloot.core.LootService;
import io.github.ve6om.ownloot.core.LootStats;
import io.github.ve6om.ownloot.core.PlayerLootStore;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Breaking loot blocks: protection with a Lootr-style confirmation, and decorated pots
 * that drop each player's own loot instead of shattering for everyone.
 */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {
    @Shadow
    protected ServerLevel level;

    @Shadow
    @Final
    protected ServerPlayer player;

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void ownloot$protectLoot(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!LootRules.isProtectedBlock(be)) return;

        if (be instanceof DecoratedPotBlockEntity pot && LootService.lootPot(pot, player, false)) {
            // Hitting a loot pot gives this player their loot; the pot stays for everyone else.
            ownloot$refuse(be, cir);
            return;
        }

        PlayerLootStore store = ((LootHolder) be).ownloot$store();
        int copies = store == null ? 0 : store.size();
        Component denial = LootRules.breakDenial(player, GlobalPos.of(level.dimension(), pos.immutable()), copies, ownloot$name(be));
        if (denial != null) {
            if (be instanceof DecoratedPotBlockEntity && !player.isShiftKeyDown()) {
                denial = Component.literal("You already have your loot from this pot.").withStyle(ChatFormatting.GRAY);
            }
            Compat.actionBar(player, denial);
            LootStats.blockedBreak();
            ownloot$refuse(be, cir);
        }
    }

    /**
     * Runs only once vanilla has decided the block really breaks (right before
     * playerWillDestroy). Wipes the loot table first, otherwise a block that keeps its loot
     * table as an item (shulker boxes, pots) could be picked up and placed again for new rolls.
     */
    @Inject(method = "destroyBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;playerWillDestroy(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private void ownloot$wipeOnBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!LootRules.isProtectedBlock(be)) return;
        if (be instanceof RandomizableContainerBlockEntity container) container.setLootTable(null);
        else if (be instanceof DecoratedPotBlockEntity pot) pot.setLootTable(null);
        else if (be instanceof BrushableBlockEntity brushable) ((BrushableBlockEntityAccessor) brushable).ownloot$setLootTable(null);
        PlayerLootStore store = ((LootHolder) be).ownloot$store();
        if (store != null) store.clear();
        LootStats.confirmedBreak();
    }

    /**
     * Cancels the break and puts the block back on the player's screen, block entity data
     * included (pots would otherwise lose their sherd pattern until the chunk reloads).
     */
    @Unique
    private void ownloot$refuse(BlockEntity be, CallbackInfoReturnable<Boolean> cir) {
        player.connection.send(new ClientboundBlockUpdatePacket(level, be.getBlockPos()));
        Packet<?> data = be.getUpdatePacket();
        if (data != null) player.connection.send(data);
        cir.setReturnValue(false);
    }

    @Unique
    private static String ownloot$name(BlockEntity be) {
        if (be instanceof DecoratedPotBlockEntity) return "pot";
        if (be instanceof BrushableBlockEntity) return "block";
        return "container";
    }
}
