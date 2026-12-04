package io.github.ve6om.ownloot.mixin;

import net.minecraft.entity.item.EntityMinecartContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EntityMinecartContainer.class)
public interface EntityMinecartContainerAccessor {
    @Accessor("lootTableSeed")
    long ownloot$getLootTableSeed();
}
