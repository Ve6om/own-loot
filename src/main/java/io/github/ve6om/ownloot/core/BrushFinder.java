package io.github.ve6om.ownloot.core;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Who the item currently sitting in a suspicious block was rolled for. Not saved. */
public interface BrushFinder {
    @Nullable
    UUID ownloot$finder();

    void ownloot$setFinder(@Nullable UUID finder);
}
