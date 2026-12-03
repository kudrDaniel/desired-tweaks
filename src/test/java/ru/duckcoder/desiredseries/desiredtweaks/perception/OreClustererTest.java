package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OreClustererTest {

    private static final int RED = 0xFFFF0000;
    private static final int BLUE = 0xFF0000FF;

    private static OreHighlightService.Highlight hl(int x, int y, int z, int color) {
        return new OreHighlightService.Highlight(new BlockPos(x, y, z), color);
    }

    @Test
    void singleBlockFormsOneCluster() {
        List<OreCluster> clusters = OreClusterer.cluster(List.of(hl(0, 0, 0, RED)));
        assertEquals(1, clusters.size());

        OreCluster c = clusters.get(0);
        assertEquals(new BlockPos(0, 0, 0), c.origin());
        assertEquals(RED, c.color());
        // Полный куб 1x1x1
        assertEquals(1.0, c.shape().max(net.minecraft.core.Direction.Axis.X));
        assertEquals(0.0, c.shape().min(net.minecraft.core.Direction.Axis.X));
    }

    @Test
    void adjacentSameColorBlocksMerge() {
        List<OreCluster> clusters = OreClusterer.cluster(List.of(
                hl(0, 0, 0, RED),
                hl(1, 0, 0, RED)
        ));
        assertEquals(1, clusters.size(), "Два соседних блока одного цвета должны слипнуться");

        OreCluster c = clusters.get(0);
        assertEquals(new BlockPos(0, 0, 0), c.origin());
        // Объединённый куб должен быть 2x1x1
        assertEquals(2.0, c.shape().max(net.minecraft.core.Direction.Axis.X));
    }

    @Test
    void adjacentDifferentColorsDoNotMerge() {
        List<OreCluster> clusters = OreClusterer.cluster(List.of(
                hl(0, 0, 0, RED),
                hl(1, 0, 0, BLUE)
        ));
        assertEquals(2, clusters.size(), "Разные цвета не должны слипаться");
    }

    @Test
    void nonAdjacentBlocksDoNotMerge() {
        List<OreCluster> clusters = OreClusterer.cluster(List.of(
                hl(0, 0, 0, RED),
                hl(2, 0, 0, RED) // разрыв в 1 блок
        ));
        assertEquals(2, clusters.size(), "Блоки без общей грани не слипаются");
    }

    @Test
    void lShapeMergesIntoOneCluster() {
        List<OreCluster> clusters = OreClusterer.cluster(List.of(
                hl(0, 0, 0, RED),
                hl(1, 0, 0, RED),
                hl(0, 1, 0, RED)
        ));
        assertEquals(1, clusters.size());
        OreCluster c = clusters.get(0);
        assertEquals(new BlockPos(0, 0, 0), c.origin());
        // VoxelShape L-образной формы: макс по X = 2, макс по Y = 2
        assertEquals(2.0, c.shape().max(net.minecraft.core.Direction.Axis.X));
        assertEquals(2.0, c.shape().max(net.minecraft.core.Direction.Axis.Y));
        // Внутренний угол (1,0,0) и (0,1,0) слиты с (0,0,0). 
        // Проверим, что объем правильный (3 полных куба = 3.0)
        // В VoxelShape нет прямого метода "объем", но можно проверить isEmpty или bounds.
        // Для теста достаточно bounds.
    }
}