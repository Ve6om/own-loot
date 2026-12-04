package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.OwnLoot;
import io.github.ve6om.ownloot.core.LootRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Loot blocks get bedrock-level blast resistance. Creepers and TNT go through this base
 * method too, so one hook covers every explosion. Blocks without a block entity bail out
 * before any lookup.
 */
@Mixin(ExplosionDamageCalculator.class)
public abstract class ExplosionDamageCalculatorMixin {
    @Inject(method = "getBlockExplosionResistance", at = @At("HEAD"), cancellable = true)
    private void ownloot$explosionProof(Explosion explosion, BlockGetter getter, BlockPos pos, BlockState state, FluidState fluid,
                                        CallbackInfoReturnable<Optional<Float>> cir) {
        if (!state.hasBlockEntity() || !OwnLoot.config().explosionProof) return;
        if (LootRules.isProtectedBlock(getter.getBlockEntity(pos))) {
            cir.setReturnValue(Optional.of(3_600_000.0F));
        }
    }
}
