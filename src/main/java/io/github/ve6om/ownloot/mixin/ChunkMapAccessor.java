package io.github.ve6om.ownloot.mixin;

import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;

/** Lets /ownloot stats walk the loaded chunks. Only used on demand. */
@Mixin(ChunkMap.class)
public interface ChunkMapAccessor {
    /** Loaded chunks. getChunks() is gone in 1.21.11, but this field is on every version we support. */
    @Accessor("visibleChunkMap")
    Long2ObjectLinkedOpenHashMap<ChunkHolder> ownloot$visibleChunks();
}
