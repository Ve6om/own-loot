package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.core.LootRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hoppers and hopper minecarts treat protected loot containers as if nothing were there. */
@Mixin(HopperBlockEntity.class)
public abstract class HopperBlockEntityMixin {
    @Inject(method = "getContainerAt(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;DDD)Lnet/minecraft/world/Container;",
            at = @At("RETURN"), cancellable = true)
    private static void ownloot$hideLoot(Level level, BlockPos pos, BlockState state, double x, double y, double z,
                                         CallbackInfoReturnable<Container> cir) {
        if (ownloot$isLoot(cir.getReturnValue())) cir.setReturnValue(null);
    }

    @Unique
    private static boolean ownloot$isLoot(Container container) {
        if (container instanceof RandomizableContainerBlockEntity be) return LootRules.isProtected(be);
        if (container instanceof ContainerEntity entity) return LootRules.isProtected(entity);
        if (container instanceof DecoratedPotBlockEntity pot) return LootRules.isProtected(pot);
        // Double chests come back as a CompoundContainer of both halves.
        if (container instanceof CompoundContainer compound) {
            CompoundContainerAccessor halves = (CompoundContainerAccessor) compound;
            return ownloot$isLoot(halves.ownloot$first()) || ownloot$isLoot(halves.ownloot$second());
        }
        return false;
    }
}
