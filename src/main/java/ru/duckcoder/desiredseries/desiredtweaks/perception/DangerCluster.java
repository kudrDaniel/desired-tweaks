package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Set;

public record DangerCluster(
        BlockPos origin,
        AABB bounds,
        Set<BlockPos> blocks,
        List<BlockPos> renderPoints
) {
    public DangerCluster {
        blocks = Set.copyOf(blocks);
        renderPoints = List.copyOf(renderPoints);
    }
}
