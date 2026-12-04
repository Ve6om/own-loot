package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.core.LootHolder;
import io.github.ve6om.ownloot.core.LootRules;
import io.github.ve6om.ownloot.core.LootService;
import io.github.ve6om.ownloot.core.PlayerLootStore;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecartContainer;
//? if >=1.21.2 {
/*import net.minecraft.world.entity.vehicle.AbstractChestBoat;
*///?} else
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Chest minecarts and chest boats (including bamboo chest rafts). Vanilla rolls their loot
 * inside ContainerEntity's default methods, so the item accessors are short-circuited here
 * for protected entities: anything reading them without a player sees the empty inventory.
 */
//? if >=1.21.2 {
/*@Mixin({AbstractMinecartContainer.class, AbstractChestBoat.class})
*///?} else
@Mixin({AbstractMinecartContainer.class, ChestBoat.class})
public abstract class ContainerEntityMixin implements LootHolder {
    @Unique
    @Nullable
    private PlayerLootStore ownloot$store;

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

    @Unique
    private ContainerEntity ownloot$self() {
        return (ContainerEntity) this;
    }

    @Unique
    private boolean ownloot$protected() {
        return LootRules.isProtected(ownloot$self());
    }

    @Unique
    private NonNullList<ItemStack> ownloot$items() {
        return ownloot$self().getItemStacks();
    }

    @Inject(method = "createMenu(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/inventory/AbstractContainerMenu;",
            at = @At("HEAD"), cancellable = true)
    private void ownloot$openPerPlayer(int id, Inventory inventory, Player player, CallbackInfoReturnable<AbstractContainerMenu> cir) {
        if (!(player instanceof ServerPlayer serverPlayer) || player.isSpectator() || !ownloot$protected()) return;
        AbstractContainerMenu menu = LootService.openEntity(ownloot$self(), id, inventory, serverPlayer);
        if (menu != null) cir.setReturnValue(menu);
    }

    @Inject(method = "getItem", at = @At("HEAD"), cancellable = true)
    private void ownloot$getItem(int slot, CallbackInfoReturnable<ItemStack> cir) {
        if (ownloot$protected()) cir.setReturnValue(ownloot$items().get(slot));
    }

    @Inject(method = "removeItem", at = @At("HEAD"), cancellable = true)
    private void ownloot$removeItem(int slot, int amount, CallbackInfoReturnable<ItemStack> cir) {
        if (ownloot$protected()) cir.setReturnValue(ContainerHelper.removeItem(ownloot$items(), slot, amount));
    }

    @Inject(method = "removeItemNoUpdate", at = @At("HEAD"), cancellable = true)
    private void ownloot$removeItemNoUpdate(int slot, CallbackInfoReturnable<ItemStack> cir) {
        if (ownloot$protected()) cir.setReturnValue(ContainerHelper.takeItem(ownloot$items(), slot));
    }

    @Inject(method = "setItem", at = @At("HEAD"), cancellable = true)
    private void ownloot$setItem(int slot, ItemStack stack, CallbackInfo ci) {
        if (ownloot$protected()) {
            ownloot$items().set(slot, stack);
            ci.cancel();
        }
    }

    @Inject(method = "clearContent", at = @At("HEAD"), cancellable = true)
    private void ownloot$clearContent(CallbackInfo ci) {
        if (ownloot$protected()) {
            ownloot$items().clear();
            ci.cancel();
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void ownloot$save(/*? if >=1.21.6 {*//*net.minecraft.world.level.storage.ValueOutput tag*//*?} else {*/CompoundTag tag/*?}*/, CallbackInfo ci) {
        if (ownloot$store != null) {
            Entity self = (Entity) (Object) this;
            ownloot$store.save(tag, /*? if <1.21.6 {*/self.registryAccess(), /*?}*/self.level());
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void ownloot$load(/*? if >=1.21.6 {*//*net.minecraft.world.level.storage.ValueInput tag*//*?} else {*/CompoundTag tag/*?}*/, CallbackInfo ci) {
        if (/*? if >=1.21.6 {*//*tag.childrenList(PlayerLootStore.TAG).isPresent()*//*?} else {*/tag.contains(PlayerLootStore.TAG)/*?}*/) {
            ownloot$getOrCreateStore().load(tag/*? if <1.21.6 {*/, ((Entity) (Object) this).registryAccess()/*?}*/);
        }
    }
}
