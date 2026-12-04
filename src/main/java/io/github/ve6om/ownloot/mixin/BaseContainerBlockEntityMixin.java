package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.core.LootHolder;
import io.github.ve6om.ownloot.core.PlayerLootStore;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Saves per-player loot with the container's own block entity data (and so with its chunk). */
@Mixin(BaseContainerBlockEntity.class)
public abstract class BaseContainerBlockEntityMixin {
    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void ownloot$save(/*? if >=1.21.6 {*//*net.minecraft.world.level.storage.ValueOutput tag*//*?} else {*/CompoundTag tag, HolderLookup.Provider registries/*?}*/, CallbackInfo ci) {
        if (this instanceof LootHolder holder) {
            PlayerLootStore store = holder.ownloot$store();
            if (store != null) store.save(tag, /*? if <1.21.6 {*/registries, /*?}*/((BlockEntity) (Object) this).getLevel());
        }
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void ownloot$load(/*? if >=1.21.6 {*//*net.minecraft.world.level.storage.ValueInput tag*//*?} else {*/CompoundTag tag, HolderLookup.Provider registries/*?}*/, CallbackInfo ci) {
        if (this instanceof LootHolder holder && /*? if >=1.21.6 {*//*tag.childrenList(PlayerLootStore.TAG).isPresent()*//*?} else {*/tag.contains(PlayerLootStore.TAG)/*?}*/) {
            holder.ownloot$getOrCreateStore().load(tag/*? if <1.21.6 {*/, registries/*?}*/);
        }
    }
}
