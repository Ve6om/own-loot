package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.core.BreakConfirmation;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin implements BreakConfirmation {
    @Unique
    private Object ownloot$confirmTarget;
    @Unique
    private long ownloot$confirmExpires;

    @Override
    public boolean ownloot$confirms(Object target, long gameTime) {
        return target.equals(ownloot$confirmTarget) && gameTime <= ownloot$confirmExpires;
    }

    @Override
    public void ownloot$arm(Object target, long expiresAt) {
        ownloot$confirmTarget = target;
        ownloot$confirmExpires = expiresAt;
    }
}
