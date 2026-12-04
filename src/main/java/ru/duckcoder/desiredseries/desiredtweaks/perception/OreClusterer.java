package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.*;

/**
 * Логика объединения соседних блоков в кластеры.
 */
public final class OreClusterer {

    private OreClusterer() {}

    /**
     * Группирует блоки по 6-сторонней смежности, но только если у них одинаковый цвет.
     * Затем объединяет их формы в один VoxelShape.
     */
    public static List<OreCluster> cluster(List<OreHighlightService.Highlight> highlights) {
        List<OreCluster> result = new ArrayList<>();
        
        // Группируем все подсвеченные блоки по цвету
        Map<Integer, Set<BlockPos>> byColor = new HashMap<>();
        for (OreHighlightService.Highlight hl : highlights) {
            byColor.computeIfAbsent(hl.color(), k -> new HashSet<>()).add(hl.pos());
        }

        // Для каждого цвета ищем связные компоненты (BFS)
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
        // Находим минимальные координаты для origin (относительно него будем строить форму)
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        for (BlockPos pos : blocks) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
        }
        BlockPos origin = new BlockPos(minX, minY, minZ);

        // Объединяем формы всех блоков в одну
        VoxelShape merged = Shapes.empty();
        for (BlockPos pos : blocks) {
            // Смещаем полный куб относительно origin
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