package io.github.ve6om.ownloot.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import io.github.ve6om.ownloot.core.BrushFinder;
import io.github.ve6om.ownloot.core.LootHolder;
import io.github.ve6om.ownloot.core.LootRules;
import io.github.ve6om.ownloot.core.LootService;
import io.github.ve6om.ownloot.core.PlayerLootStore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suspicious sand and gravel: each player brushes out their own find, and the block stays
 * suspicious (reset to undusted) for the next player instead of turning into plain sand.
 */
@Mixin(BrushableBlockEntity.class)
public abstract class BrushableBlockEntityMixin implements LootHolder, BrushFinder {
    @Unique
    @Nullable
    private PlayerLootStore ownloot$store;

    @Unique
    @Nullable
    private UUID ownloot$finder;

    @Override
    @Nullable
    public UUID ownloot$finder() {
        return ownloot$finder;
    }

    @Override
    public void ownloot$setFinder(@Nullable UUID finder) {
        ownloot$finder = finder;
    }

    @Override
    @Nullable
    public PlayerLootStore ownloot$store() {
        return ownloot$store;
    }

    @Override
    public PlayerLootStore ownloot$getOrCreateStore() {
        if (ownloot$store == null) ownloot$store = new PlayerLootStore();
        return ownloot$store;
    }

    @Inject(method = "unpackLootTable", at = @At("HEAD"), cancellable = true)
    //? if >=26.1 {
    /*private void ownloot$perPlayerFind(ServerLevel level, net.minecraft.world.entity.LivingEntity player, net.minecraft.world.item.ItemInstance brush, CallbackInfo ci) {
    *///?} else if >=1.21.11 {
    /*private void ownloot$perPlayerFind(ServerLevel level, net.minecraft.world.entity.LivingEntity player, ItemStack brush, CallbackInfo ci) {
    *///?} else if >=1.21.2 {
    /*private void ownloot$perPlayerFind(ServerLevel level, Player player, ItemStack brush, CallbackInfo ci) {
    *///?} else {
    private void ownloot$perPlayerFind(Player player, CallbackInfo ci) {
        ItemStack brush = null;
    //?}
        BrushableBlockEntity self = (BrushableBlockEntity) (Object) this;
        if (!LootRules.isProtected(self)) return;
        // Players get their own find. Anything else (modded mobs, machines) gets nothing,
        // otherwise it would use up the one shared roll.
        if (player instanceof ServerPlayer serverPlayer) LootService.rollBrushable(self, serverPlayer, brush);
        ci.cancel();
    }

    /** A loot block doesn't turn into plain sand/gravel. It resets for the next player instead. */
    @WrapWithCondition(method = "brushingCompleted",
            //? if >=26.1 {
            /*at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean ownloot$keepBlock(ServerLevel level, BlockPos pos, BlockState newState) {
            *///?} else if >=1.21.2 {
            /*at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean ownloot$keepBlock(ServerLevel level, BlockPos pos, BlockState newState, int flags) {
            *///?} else {
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean ownloot$keepBlock(Level level, BlockPos pos, BlockState newState, int flags) {
            //?}
        BrushableBlockEntity self = (BrushableBlockEntity) (Object) this;
        if (!LootRules.isProtected(self)) return true;
        LootService.finishBrushing(self);
        BrushableBlockEntityAccessor access = (BrushableBlockEntityAccessor) self;
        access.ownloot$setBrushCount(0);
        access.ownloot$setHitDirection(null);
        BlockState current = self.getBlockState();
        if (current.hasProperty(BlockStateProperties.DUSTED)) {
            level.setBlock(pos, current.setValue(BlockStateProperties.DUSTED, 0), 3);
        }
        self.setChanged();
        return false;
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void ownloot$save(/*? if >=1.21.6 {*//*net.minecraft.world.level.storage.ValueOutput tag*//*?} else {*/CompoundTag tag, HolderLookup.Provider registries/*?}*/, CallbackInfo ci) {
        if (ownloot$store != null) ownloot$store.save(tag, /*? if <1.21.6 {*/registries, /*?}*/((BrushableBlockEntity) (Object) this).getLevel());
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void ownloot$load(/*? if >=1.21.6 {*//*net.minecraft.world.level.storage.ValueInput tag*//*?} else {*/CompoundTag tag, HolderLookup.Provider registries/*?}*/, CallbackInfo ci) {
        if (/*? if >=1.21.6 {*//*tag.childrenList(PlayerLootStore.TAG).isPresent()*//*?} else {*/tag.contains(PlayerLootStore.TAG)/*?}*/) ownloot$getOrCreateStore().load(tag/*? if <1.21.6 {*/, registries/*?}*/);
    }
}
