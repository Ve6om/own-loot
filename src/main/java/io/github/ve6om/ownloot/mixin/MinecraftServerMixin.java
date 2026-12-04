package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.OwnLoot;
import io.github.ve6om.ownloot.core.LootIndicator;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
    @Unique
    private static boolean ownloot$audited;

    @Inject(method = "tickServer", at = @At("TAIL"))
    private void ownloot$tick(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        // Dev runs only (-Downloot.auditMixins=true). Loads every mixin target right away
        // so a broken hook shows up at startup, not the first time a player hits it.
        if (!ownloot$audited && Boolean.getBoolean("ownloot.auditMixins")) {
            ownloot$audited = true;
            MixinEnvironment.getCurrentEnvironment().audit();
            OwnLoot.LOGGER.info("Mixin audit finished: every mixin target loaded");
        }
        LootIndicator.tick((MinecraftServer) (Object) this);
    }
}
