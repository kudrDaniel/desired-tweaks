package ru.duckcoder.desiredseries.desiredtweaks.perception;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.VoxelShape;

public record OreCluster(BlockPos origin, VoxelShape shape, int color, Set<BlockPos> blocks) {
    public OreCluster {
        blocks = Set.copyOf(blocks);
    }
}
