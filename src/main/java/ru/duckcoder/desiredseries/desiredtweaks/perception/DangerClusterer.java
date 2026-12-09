package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;

public final class DangerClusterer {
    public static final int MAX_CLUSTER_SIZE = 64;

    private DangerClusterer() {}

    public static List<DangerCluster> cluster(Set<BlockPos> positions) {
        if (positions.isEmpty()) {
            return List.of();
        }

        List<DangerCluster> result = new ArrayList<>();
        Set<BlockPos> unvisited = new HashSet<>(positions);

        while (!unvisited.isEmpty()) {
            BlockPos start = unvisited.iterator().next();
            Set<BlockPos> component = new HashSet<>();
            Queue<BlockPos> queue = new LinkedList<>();

            queue.add(start);
            unvisited.remove(start);

            while (!queue.isEmpty() && component.size() < MAX_CLUSTER_SIZE) {
                BlockPos curr = queue.poll();
                component.add(curr);

                if (component.size() >= MAX_CLUSTER_SIZE) {
                    unvisited.addAll(queue);
                    break;
                }

                for (Direction dir : Direction.values()) {
                    BlockPos neighbor = curr.relative(dir);
                    if (unvisited.remove(neighbor)) {
                        queue.add(neighbor);
                    }
                }
            }

            result.add(createCluster(component));
        }

        return result;
    }

    private static DangerCluster createCluster(Set<BlockPos> blocks) {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;

        for (BlockPos pos : blocks) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
        }

        BlockPos origin = new BlockPos(minX, minY, minZ);
        AABB bounds = new AABB(minX, minY, minZ, maxX + 1.0, maxY + 1.0, maxZ + 1.0);
        return new DangerCluster(origin, bounds, blocks);
    }
}
