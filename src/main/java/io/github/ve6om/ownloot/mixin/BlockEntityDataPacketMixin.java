package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.core.SyncFilter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Block entity update packets never carry per-player loot. */
@Mixin(ClientboundBlockEntityDataPacket.class)
public abstract class BlockEntityDataPacketMixin {
    @ModifyArg(method = "create(Lnet/minecraft/world/level/block/entity/BlockEntity;Ljava/util/function/BiFunction;)Lnet/minecraft/network/protocol/game/ClientboundBlockEntityDataPacket;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/game/ClientboundBlockEntityDataPacket;<init>(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntityType;Lnet/minecraft/nbt/CompoundTag;)V"),
            index = 2)
    private static CompoundTag ownloot$strip(CompoundTag tag) {
        return SyncFilter.strip(tag);
    }
}
