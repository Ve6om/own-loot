package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.core.SyncFilter;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.SPacketChunkData;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Chunk packets never carry per-player loot either. */
@Mixin(SPacketChunkData.class)
public abstract class SPacketChunkDataMixin {
    @Shadow
    private List<NBTTagCompound> tileEntityTags;

    @Inject(method = "<init>(Lnet/minecraft/world/chunk/Chunk;I)V", at = @At("RETURN"))
    private void ownloot$strip(Chunk chunk, int changedSections, CallbackInfo ci) {
        for (int i = 0; i < tileEntityTags.size(); i++) {
            tileEntityTags.set(i, SyncFilter.strip(tileEntityTags.get(i)));
        }
    }
}
