package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.core.LootRules;
import io.github.ve6om.ownloot.core.LootService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoubleBlockCombiner;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Double chests open through a provider inside ChestBlock that rolls both halves into the
 * shared inventory. When either half is protected, swap in a provider that uses per-player
 * copies. Single chests are handled by the block entity mixin.
 */
@Mixin(ChestBlock.class)
public abstract class ChestBlockMixin {
    @Inject(method = "getMenuProvider", at = @At("HEAD"), cancellable = true)
    private void ownloot$doubleChest(BlockState state, Level level, BlockPos pos, CallbackInfoReturnable<MenuProvider> cir) {
        if (level.isClientSide() || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) return;
        Direction toOther = ChestBlock.getConnectedDirection(state);
        BlockPos otherPos = pos.relative(toOther);
        BlockState otherState = level.getBlockState(otherPos);
        if (!otherState.is(state.getBlock()) || otherState.getValue(ChestBlock.TYPE) == ChestType.SINGLE
                || ChestBlock.getConnectedDirection(otherState) != toOther.getOpposite()) return;
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity here) || !(level.getBlockEntity(otherPos) instanceof ChestBlockEntity other)) return;
        if (!LootRules.isProtected(here) && !LootRules.isProtected(other)) return;
        // Same rule as vanilla: a cat or solid block on either half keeps it shut.
        if (ChestBlock.isChestBlockedAt(level, pos) || ChestBlock.isChestBlockedAt(level, otherPos)) {
            cir.setReturnValue(null);
            return;
        }
        boolean hereIsFirst = ChestBlock.getBlockType(state) == DoubleBlockCombiner.BlockType.FIRST;
        cir.setReturnValue(hereIsFirst ? LootService.doubleChestProvider(here, other) : LootService.doubleChestProvider(other, here));
    }
}
