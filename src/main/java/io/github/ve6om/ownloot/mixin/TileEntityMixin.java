package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.core.LootHolder;
import io.github.ve6om.ownloot.core.PlayerLootStore;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Saves per-player loot with the container's own tile entity data (and so with its chunk).
 * Every subclass calls these through super, so hooking the base class covers modded
 * containers too.
 */
@Mixin(TileEntity.class)
public abstract class TileEntityMixin {
    @Shadow
    protected World world;

    @Inject(method = "writeToNBT", at = @At("RETURN"))
    private void ownloot$save(NBTTagCompound compound, CallbackInfoReturnable<NBTTagCompound> cir) {
        if ((Object) this instanceof LootHolder) {
            PlayerLootStore store = ((LootHolder) (Object) this).ownloot$store();
            if (store != null) store.save(compound, world);
        }
    }

    @Inject(method = "readFromNBT", at = @At("RETURN"))
    private void ownloot$load(NBTTagCompound compound, CallbackInfo ci) {
        if ((Object) this instanceof LootHolder && compound.hasKey(PlayerLootStore.TAG)) {
            ((LootHolder) (Object) this).ownloot$getOrCreateStore().load(compound);
        }
    }
}
