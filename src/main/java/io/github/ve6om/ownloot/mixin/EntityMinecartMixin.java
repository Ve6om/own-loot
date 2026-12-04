package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.OwnLoot;
import io.github.ve6om.ownloot.config.OwnLootConfig;
import io.github.ve6om.ownloot.core.LootHolder;
import io.github.ve6om.ownloot.core.LootRules;
import io.github.ve6om.ownloot.core.LootStats;
import io.github.ve6om.ownloot.core.PlayerLootStore;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartContainer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;
import net.minecraft.util.text.ITextComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Break and explosion protection for loot minecarts. */
@Mixin(EntityMinecart.class)
public abstract class EntityMinecartMixin {
    @Inject(method = "attackEntityFrom", at = @At("HEAD"), cancellable = true)
    private void ownloot$protectLootCart(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof EntityMinecartContainer)) return;
        EntityMinecartContainer cart = (EntityMinecartContainer) (Object) this;
        if (cart.world.isRemote || !LootRules.isProtected(cart)) return;
        if (source.isExplosion() && OwnLoot.config().explosionProof) {
            cir.setReturnValue(false);
            return;
        }
        if (!(source.getTrueSource() instanceof EntityPlayerMP)) {
            // Mobs, arrows from dispensers and the like can't break it either. Void damage and /kill still work.
            if (OwnLoot.config().breakProtection != OwnLootConfig.BreakRule.ANYONE && !source.canHarmInCreative()) {
                cir.setReturnValue(false);
            }
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) source.getTrueSource();
        PlayerLootStore store = ((LootHolder) cart).ownloot$store();
        ITextComponent denial = LootRules.breakDenial(player, cart.getUniqueID(), store == null ? 0 : store.size(), "minecart");
        if (denial != null) {
            player.sendStatusMessage(denial, true);
            LootStats.blockedBreak();
            cir.setReturnValue(false);
        }
    }
}
