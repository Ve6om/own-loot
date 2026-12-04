package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.core.LootHolder;
import io.github.ve6om.ownloot.core.LootRules;
import io.github.ve6om.ownloot.core.PlayerLootStore;
import net.minecraft.entity.item.EntityMinecartContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

/** Chest and hopper minecarts (mineshafts): the same rules as loot blocks. */
@Mixin(EntityMinecartContainer.class)
public abstract class EntityMinecartContainerMixin implements LootHolder {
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

    @Inject(method = "addLoot", at = @At("HEAD"), cancellable = true)
    private void ownloot$skipSharedRoll(@Nullable EntityPlayer player, CallbackInfo ci) {
        if (player == null && LootRules.isProtected((EntityMinecartContainer) (Object) this)) ci.cancel();
    }

    @Inject(method = "isItemValidForSlot", at = @At("HEAD"), cancellable = true)
    private void ownloot$noInsert(int index, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (LootRules.isProtected((EntityMinecartContainer) (Object) this)) cir.setReturnValue(false);
    }

    @Inject(method = "writeEntityToNBT", at = @At("RETURN"))
    private void ownloot$save(NBTTagCompound compound, CallbackInfo ci) {
        if (ownloot$store != null) ownloot$store.save(compound, ((EntityMinecartContainer) (Object) this).world);
    }

    @Inject(method = "readEntityFromNBT", at = @At("RETURN"))
    private void ownloot$load(NBTTagCompound compound, CallbackInfo ci) {
        if (compound.hasKey(PlayerLootStore.TAG)) ownloot$getOrCreateStore().load(compound);
    }
}
