package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.core.LootView;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryLargeChest;
import net.minecraft.tileentity.TileEntityChest;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Chests recount their viewers every few seconds by checking whether a player's open
 * container is this chest. A player looking at their own copy has a different inventory,
 * so without this the lid would snap shut while they're still looking inside.
 */
@Mixin(TileEntityChest.class)
public abstract class TileEntityChestMixin {
    @Redirect(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/inventory/ContainerChest;getLowerChestInventory()Lnet/minecraft/inventory/IInventory;"))
    private IInventory ownloot$countOwnCopies(ContainerChest container) {
        IInventory inventory = container.getLowerChestInventory();
        if (ownloot$isMine(inventory)) return (IInventory) (Object) this;
        if (inventory instanceof InventoryLargeChest) {
            InventoryLargeChestAccessor halves = (InventoryLargeChestAccessor) inventory;
            if (ownloot$isMine(halves.ownloot$upper()) || ownloot$isMine(halves.ownloot$lower())) return (IInventory) (Object) this;
        }
        return inventory;
    }

    @Unique
    private boolean ownloot$isMine(IInventory inventory) {
        return inventory instanceof LootView && ((LootView) inventory).owner() == (Object) this;
    }
}
