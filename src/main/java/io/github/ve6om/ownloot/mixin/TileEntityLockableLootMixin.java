package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.core.LootHolder;
import io.github.ve6om.ownloot.core.LootRules;
import io.github.ve6om.ownloot.core.PlayerLootStore;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityLockableLoot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

@Mixin(TileEntityLockableLoot.class)
public abstract class TileEntityLockableLootMixin implements LootHolder {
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

    /**
     * Hoppers, pipes, comparators and block breaking read the container with no player,
     * which in vanilla rolls the loot into the shared inventory. For protected containers
     * that roll is skipped, so automation sees an empty container and nothing drops.
     */
    @Inject(method = "fillWithLoot", at = @At("HEAD"), cancellable = true)
    private void ownloot$skipSharedRoll(@Nullable EntityPlayer player, CallbackInfo ci) {
        if (player == null && LootRules.isProtected((TileEntityLockableLoot) (Object) this)) ci.cancel();
    }

    /** Pipes and hoppers must not push items into the hidden shared inventory. */
    @Inject(method = "isItemValidForSlot", at = @At("HEAD"), cancellable = true)
    private void ownloot$noInsert(int index, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (LootRules.isProtected((TileEntityLockableLoot) (Object) this)) cir.setReturnValue(false);
    }
}
