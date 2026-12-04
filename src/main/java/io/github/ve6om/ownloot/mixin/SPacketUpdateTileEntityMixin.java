package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.core.SyncFilter;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tile entity update packets never carry per-player loot. */
@Mixin(SPacketUpdateTileEntity.class)
public abstract class SPacketUpdateTileEntityMixin {
    @Shadow
    private NBTTagCompound nbt;

    @Inject(method = "<init>(Lnet/minecraft/util/math/BlockPos;ILnet/minecraft/nbt/NBTTagCompound;)V", at = @At("RETURN"))
    private void ownloot$strip(BlockPos pos, int type, NBTTagCompound tag, CallbackInfo ci) {
        nbt = SyncFilter.strip(nbt);
    }
}
