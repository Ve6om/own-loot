package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.core.BreakConfirmation;
import io.github.ve6om.ownloot.core.LootService;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EntityPlayerMP.class)
public abstract class EntityPlayerMPMixin implements BreakConfirmation {
    @Unique
    private Object ownloot$confirmTarget;
    @Unique
    private long ownloot$confirmExpires;

    /**
     * Chests, dispensers, droppers, hoppers, shulker boxes and container minecarts all open
     * through here. A protected loot container is swapped for this player's own copy, and
     * vanilla does the rest (lock checks, the window packet, lid animation).
     */
    @ModifyVariable(method = "displayGUIChest", at = @At("HEAD"), argsOnly = true)
    private IInventory ownloot$openPerPlayer(IInventory inventory) {
        return LootService.forPlayer(inventory, (EntityPlayerMP) (Object) this);
    }

    @Override
    public boolean ownloot$confirms(Object target, long worldTime) {
        return target.equals(ownloot$confirmTarget) && worldTime <= ownloot$confirmExpires;
    }

    @Override
    public void ownloot$arm(Object target, long expiresAt) {
        ownloot$confirmTarget = target;
        ownloot$confirmExpires = expiresAt;
    }
}
