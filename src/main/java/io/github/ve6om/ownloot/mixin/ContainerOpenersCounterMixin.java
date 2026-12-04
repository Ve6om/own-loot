package io.github.ve6om.ownloot.mixin;

import io.github.ve6om.ownloot.core.LootHolder;
import io.github.ve6om.ownloot.core.LootView;
import net.minecraft.core.BlockPos;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * Chests and barrels recount their viewers every few ticks by checking whether a player's
 * open menu is that block. A player looking at their own copy has a different container,
 * so without this the lid would snap shut while they're still looking inside.
 */
@Mixin(ContainerOpenersCounter.class)
public abstract class ContainerOpenersCounterMixin {
    //? if >=1.21.9 {
    /*@Inject(method = "getEntitiesWithContainerOpen", at = @At("RETURN"), cancellable = true)
    private void ownloot$countLootViewers(Level level, BlockPos pos, CallbackInfoReturnable<List<net.minecraft.world.entity.ContainerUser>> cir) {
    *///?} else {
    @Inject(method = "getPlayersWithContainerOpen", at = @At("RETURN"), cancellable = true)
    private void ownloot$countLootViewers(Level level, BlockPos pos, CallbackInfoReturnable<List<Player>> cir) {
    //?}
        // Plain chests and barrels (no per-player copies) skip the extra entity search.
        if (!(level.getBlockEntity(pos) instanceof LootHolder holder) || holder.ownloot$store() == null) return;
        List<Player> viewers = level.getEntities(EntityTypeTest.forClass(Player.class), new AABB(pos).inflate(8.0),
                player -> !player.isSpectator() && ownloot$viewsLootAt(player, pos));
        if (!viewers.isEmpty()) cir.setReturnValue(ownloot$merge(cir.getReturnValue(), viewers));
    }

    /** Players are what vanilla lists on every version (as ContainerUser from 1.21.9 on). */
    @Unique
    @SuppressWarnings("unchecked")
    private static <T> List<T> ownloot$merge(List<T> original, List<Player> viewers) {
        List<T> merged = new ArrayList<>(original);
        for (Player p : viewers) {
            if (!merged.contains(p)) merged.add((T) p);
        }
        return merged;
    }

    @Unique
    private static boolean ownloot$viewsLootAt(Player player, BlockPos pos) {
        if (!(player.containerMenu instanceof ChestMenu menu)) return false;
        Container container = menu.getContainer();
        if (container instanceof CompoundContainer compound) {
            CompoundContainerAccessor halves = (CompoundContainerAccessor) compound;
            return ownloot$isViewAt(halves.ownloot$first(), pos) || ownloot$isViewAt(halves.ownloot$second(), pos);
        }
        return ownloot$isViewAt(container, pos);
    }

    @Unique
    private static boolean ownloot$isViewAt(Container container, BlockPos pos) {
        return container instanceof LootView view && pos.equals(view.ownerPos());
    }
}
