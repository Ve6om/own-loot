package io.github.ve6om.ownloot.mixin;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Suspicious sand/gravel keeps its loot table in private fields with no getters in 1.21.1. */
@Mixin(BrushableBlockEntity.class)
public interface BrushableBlockEntityAccessor {
    @Accessor("lootTable")
    @Nullable
    ResourceKey<LootTable> ownloot$getLootTable();

    @Accessor("lootTable")
    void ownloot$setLootTable(@Nullable ResourceKey<LootTable> table);

    @Accessor("lootTableSeed")
    long ownloot$getLootTableSeed();

    @Accessor("item")
    ItemStack ownloot$getItem();

    @Accessor("item")
    void ownloot$setItem(ItemStack item);

    @Accessor("brushCount")
    void ownloot$setBrushCount(int count);

    @Accessor("hitDirection")
    void ownloot$setHitDirection(@Nullable Direction direction);
}
