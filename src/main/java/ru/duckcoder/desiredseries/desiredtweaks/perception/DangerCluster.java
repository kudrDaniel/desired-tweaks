package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

import java.util.Set;

public record DangerCluster(BlockPos origin, AABB bounds, Set<BlockPos> blocks) {
    public DangerCluster {
        blocks = Set.copyOf(blocks);
    }
}
