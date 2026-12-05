package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;

import java.util.Optional;

public interface BlockAccess {
    Optional<BlockSnapshot> sample(BlockPos pos);
}