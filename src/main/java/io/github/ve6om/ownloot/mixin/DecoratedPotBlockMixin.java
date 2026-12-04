package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.core.LootRules;
import io.github.ve6om.ownloot.core.LootService;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
//? if >=1.21.2 {
/*import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
*///?} else
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DecoratedPotBlock.class)
public abstract class DecoratedPotBlockMixin {
    /** Items put into a loot pot could never come back out, so it just wobbles instead. */
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void ownloot$noInsertIntoLootPot(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                             //? if >=1.21.2 {
                                             /*InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
                                             *///?} else
                                             InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof DecoratedPotBlockEntity pot && LootRules.isProtected(pot)) {
            //? if >=1.21.2 {
            /*cir.setReturnValue(InteractionResult.TRY_WITH_EMPTY_HAND);
            *///?} else
            cir.setReturnValue(ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION);
        }
    }

    /** An arrow from a player loots the pot for that player; anything else bounces off. */
    @Inject(method = "onProjectileHit", at = @At("HEAD"), cancellable = true)
    private void ownloot$projectile(Level level, BlockState state, BlockHitResult hit, Projectile projectile, CallbackInfo ci) {
        if (level.isClientSide() || !(level.getBlockEntity(hit.getBlockPos()) instanceof DecoratedPotBlockEntity pot)
                || !LootRules.isProtected(pot)) return;
        if (projectile.getOwner() instanceof ServerPlayer player && projectile.mayInteract(/*? if >=1.21.2 {*//*(ServerLevel) *//*?}*/level, hit.getBlockPos())) {
            LootService.lootPot(pot, player, true);
        }
        ci.cancel();
    }
}
