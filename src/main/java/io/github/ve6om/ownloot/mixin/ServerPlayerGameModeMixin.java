package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.core.Compat;
import io.github.ve6om.ownloot.core.LootHolder;
import io.github.ve6om.ownloot.core.LootRules;
import io.github.ve6om.ownloot.core.PlayerLootStore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Breaking loot containers: protection with a Lootr-style confirmation. */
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

        PlayerLootStore store = ((LootHolder) be).ownloot$store();
        int copies = store == null ? 0 : store.size();
        Component denial = LootRules.breakDenial(player, GlobalPos.of(level.dimension(), pos.immutable()), copies, "container");
        if (denial != null) {
            Compat.actionBar(player, denial);
            ownloot$refuse(be, cir);
        }
    }

    /**
     * Runs only once vanilla has decided the block really breaks (right before
     * playerWillDestroy). Wipes the loot table first, otherwise a block that keeps its loot
     * table as an item (shulker boxes) could be picked up and placed again for new rolls.
     */
    @Inject(method = "destroyBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;playerWillDestroy(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private void ownloot$wipeOnBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!LootRules.isProtectedBlock(be)) return;
        if (be instanceof RandomizableContainerBlockEntity container) container.setLootTable(null);
        PlayerLootStore store = ((LootHolder) be).ownloot$store();
        if (store != null) store.clear();
    }

    /**
     * Cancels the break and puts the block back on the player's screen, block entity data
     * included, so the client doesn't briefly show an empty or missing container.
     */
    @Unique
    private void ownloot$refuse(BlockEntity be, CallbackInfoReturnable<Boolean> cir) {
        player.connection.send(new ClientboundBlockUpdatePacket(level, be.getBlockPos()));
        Packet<?> data = be.getUpdatePacket();
        if (data != null) player.connection.send(data);
        cir.setReturnValue(false);
    }
}
