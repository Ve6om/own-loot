package io.github.ve6om.ownloot.mixin;

import net.minecraft.tileentity.TileEntityLockableLoot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TileEntityLockableLoot.class)
public interface TileEntityLockableLootAccessor {
    @Accessor("lootTableSeed")
    long ownloot$getLootTableSeed();
}
