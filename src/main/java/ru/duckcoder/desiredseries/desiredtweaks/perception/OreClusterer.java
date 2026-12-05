package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.*;

public final class OreClusterer {
    private OreClusterer() {}

    public static List<OreCluster> cluster(List<OreHighlightService.Highlight> highlights) {
        List<OreCluster> result = new ArrayList<>();
        
        Map<Integer, Set<BlockPos>> byColor = new HashMap<>();
        for (OreHighlightService.Highlight hl : highlights) {
            byColor.computeIfAbsent(hl.color(), k -> new HashSet<>()).add(hl.pos());
        }

        for (Map.Entry<Integer, Set<BlockPos>> entry : byColor.entrySet()) {
            int color = entry.getKey();
            Set<BlockPos> unvisited = new HashSet<>(entry.getValue());

            while (!unvisited.isEmpty()) {
                BlockPos start = unvisited.iterator().next();
                Set<BlockPos> component = new HashSet<>();
                Queue<BlockPos> queue = new LinkedList<>();
                
                queue.add(start);
                unvisited.remove(start);

                while (!queue.isEmpty()) {
                    BlockPos curr = queue.poll();
                    component.add(curr);

                    for (Direction dir : Direction.values()) {
                        BlockPos neighbor = curr.relative(dir);
                        if (unvisited.remove(neighbor)) {
                            queue.add(neighbor);
                        }
                    }
                }

                result.add(createCluster(component, color));
            }
        }

        return result;
    }

    private static OreCluster createCluster(Set<BlockPos> blocks, int color) {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        for (BlockPos pos : blocks) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
        }
        BlockPos origin = new BlockPos(minX, minY, minZ);

        VoxelShape merged = Shapes.empty();
        for (BlockPos pos : blocks) {
            VoxelShape blockShape = Shapes.block().move(
                    pos.getX() - minX, 
                    pos.getY() - minY, 
                    pos.getZ() - minZ
            );
            merged = Shapes.joinUnoptimized(merged, blockShape, BooleanOp.OR);
        }

        return new OreCluster(origin, merged.optimize(), color, blocks);
    }
}