package io.github.ve6om.ownloot.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.ve6om.ownloot.core.SyncFilter;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Chunk packets never carry per-player loot either. */
@Mixin(targets = "net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData$BlockEntityInfo")
public abstract class ChunkBlockEntityInfoMixin {
    @ModifyExpressionValue(method = "create",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/BlockEntity;getUpdateTag(Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/nbt/CompoundTag;"))
    private static CompoundTag ownloot$strip(CompoundTag tag) {
        return SyncFilter.strip(tag);
    }
}
