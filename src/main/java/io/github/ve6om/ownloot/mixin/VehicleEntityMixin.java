package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.OwnLoot;
import io.github.ve6om.ownloot.config.OwnLootConfig;
import io.github.ve6om.ownloot.core.Compat;
import io.github.ve6om.ownloot.core.LootHolder;
import io.github.ve6om.ownloot.core.LootRules;
import io.github.ve6om.ownloot.core.LootStats;
import io.github.ve6om.ownloot.core.PlayerLootStore;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Break and explosion protection for loot minecarts and chest boats. */
@Mixin(VehicleEntity.class)
public abstract class VehicleEntityMixin {
    //? if >=1.21.2 {
    /*@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void ownloot$protectLootVehicle(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    *///?} else {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void ownloot$protectLootVehicle(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    //?}
        if (!((Object) this instanceof ContainerEntity container) || !LootRules.isProtected(container)) return;
        if (source.is(DamageTypeTags.IS_EXPLOSION) && OwnLoot.config().explosionProof) {
            cir.setReturnValue(false);
            return;
        }
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            // Mobs, cactus, lava and the like can't break it either. Void damage and /kill still work.
            if (OwnLoot.config().breakProtection != OwnLootConfig.BreakRule.ANYONE
                    && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                cir.setReturnValue(false);
            }
        } else {
            PlayerLootStore store = ((LootHolder) container).ownloot$store();
            Component denial = LootRules.breakDenial(player, ((Entity) container).getUUID(),
                    store == null ? 0 : store.size(), container instanceof AbstractMinecart ? "minecart" : "boat");
            if (denial != null) {
                Compat.actionBar(player, denial);
                LootStats.blockedBreak();
                cir.setReturnValue(false);
            }
        }
    }
}
