package io.github.ve6om.ownloot.core;

/**
 * Added to EntityPlayerMP by mixin: the one break confirmation a player can have pending.
 * It lives on the player object, so it goes away with them; nothing global to clean up.
 */
public interface BreakConfirmation {
    /** True if {@code target} was armed and the window hasn't run out. */
    boolean ownloot$confirms(Object target, long worldTime);

    void ownloot$arm(Object target, long expiresAt);
}
