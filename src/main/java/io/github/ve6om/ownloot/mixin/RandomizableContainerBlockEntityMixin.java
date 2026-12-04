package io.github.ve6om.ownloot.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import io.github.ve6om.ownloot.core.LootHolder;
import io.github.ve6om.ownloot.core.LootRules;
import io.github.ve6om.ownloot.core.LootService;
import io.github.ve6om.ownloot.core.PlayerLootStore;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RandomizableContainerBlockEntity.class)
public abstract class RandomizableContainerBlockEntityMixin extends BaseContainerBlockEntity implements LootHolder {
    @Unique
    @Nullable
    private PlayerLootStore ownloot$store;

    protected RandomizableContainerBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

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

    /** A player opening a protected container gets their own copy instead of the shared one. */
    @Inject(method = "createMenu(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/inventory/AbstractContainerMenu;",
            at = @At("HEAD"), cancellable = true)
    private void ownloot$openPerPlayer(int id, Inventory inventory, Player player, CallbackInfoReturnable<AbstractContainerMenu> cir) {
        RandomizableContainerBlockEntity self = (RandomizableContainerBlockEntity) (Object) this;
        if (!(player instanceof ServerPlayer serverPlayer) || !LootRules.isProtected(self) || !self.canOpen(player)) return;
        AbstractContainerMenu menu = LootService.openBlock(self, id, inventory, serverPlayer);
        if (menu != null) cir.setReturnValue(menu);
    }

    /**
     * Hoppers, pipes, comparators and block breaking read the container with no player,
     * which in vanilla rolls the loot into the shared inventory. For protected containers
     * that roll is skipped, so automation sees an empty container and nothing drops.
     */
    @WrapWithCondition(method = {"isEmpty", "getItem", "removeItem", "removeItemNoUpdate", "setItem"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/RandomizableContainerBlockEntity;unpackLootTable(Lnet/minecraft/world/entity/player/Player;)V"))
    private boolean ownloot$skipSharedRoll(RandomizableContainerBlockEntity self, @Nullable Player player) {
        return player != null || !LootRules.isProtected(self);
    }

    /** Pipes and hoppers must not push items into the hidden shared inventory. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return !LootRules.isProtected((RandomizableContainerBlockEntity) (Object) this);
    }
}
