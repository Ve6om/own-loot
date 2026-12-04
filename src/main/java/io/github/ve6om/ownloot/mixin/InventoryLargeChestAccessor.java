package io.github.ve6om.ownloot.mixin;

import net.minecraft.inventory.InventoryLargeChest;
import net.minecraft.world.ILockableContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Double chests: lets a player's copy be built from the same two halves vanilla picked. */
@Mixin(InventoryLargeChest.class)
public interface InventoryLargeChestAccessor {
    @Accessor("name")
    String ownloot$name();

    @Accessor("upperChest")
    ILockableContainer ownloot$upper();

    @Accessor("lowerChest")
    ILockableContainer ownloot$lower();
}
