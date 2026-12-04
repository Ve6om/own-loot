package io.github.ve6om.ownloot.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import io.github.ve6om.ownloot.core.LootHolder;
import io.github.ve6om.ownloot.core.LootRules;
import io.github.ve6om.ownloot.core.PlayerLootStore;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Loot pots (trial chambers). Reading the pot without a player (hoppers, block drops, pipes)
 * must not roll the shared loot. Players get theirs by hitting the pot.
 */
@Mixin(DecoratedPotBlockEntity.class)
public abstract class DecoratedPotBlockEntityMixin implements LootHolder {
    @Unique
    @Nullable
    private PlayerLootStore ownloot$store;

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

    @WrapWithCondition(method = {"getTheItem", "splitTheItem", "setTheItem"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/DecoratedPotBlockEntity;unpackLootTable(Lnet/minecraft/world/entity/player/Player;)V"))
    private boolean ownloot$skipSharedRoll(DecoratedPotBlockEntity self, @Nullable Player player) {
        return player != null || !LootRules.isProtected(self);
    }

    /** No feeding items into a loot pot with hoppers or pipes. Overrides Container's default. */
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return !LootRules.isProtected((DecoratedPotBlockEntity) (Object) this);
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void ownloot$save(/*? if >=1.21.6 {*//*net.minecraft.world.level.storage.ValueOutput tag*//*?} else {*/CompoundTag tag, HolderLookup.Provider registries/*?}*/, CallbackInfo ci) {
        if (ownloot$store != null) ownloot$store.save(tag, /*? if <1.21.6 {*/registries, /*?}*/((DecoratedPotBlockEntity) (Object) this).getLevel());
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void ownloot$load(/*? if >=1.21.6 {*//*net.minecraft.world.level.storage.ValueInput tag*//*?} else {*/CompoundTag tag, HolderLookup.Provider registries/*?}*/, CallbackInfo ci) {
        if (/*? if >=1.21.6 {*//*tag.childrenList(PlayerLootStore.TAG).isPresent()*//*?} else {*/tag.contains(PlayerLootStore.TAG)/*?}*/) ownloot$getOrCreateStore().load(tag/*? if <1.21.6 {*/, registries/*?}*/);
    }
}
