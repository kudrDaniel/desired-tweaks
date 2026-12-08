package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.DangerSenseConfig;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.OreHighlightConfig;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Executor;

import static org.junit.jupiter.api.Assertions.*;

class DangerSenseServiceTest {
    private static final Executor DIRECT_EXECUTOR = task -> {
        if (task != null) {
            task.run();
        }
    };

    private static final Identifier TNT = Identifier.parse("minecraft:tnt");
    private static final Identifier GRAVEL = Identifier.parse("minecraft:gravel");
    private static final Identifier COBWEB = Identifier.parse("minecraft:cobweb");

    private static final DangerSenseConfig DANGER_CONFIG = DangerSenseConfig.parse(List.of(
            "minecraft:tnt",
            "minecraft:gravel",
            "minecraft:cobweb"));

    private static final OreHighlightConfig ORE_CONFIG = OreHighlightConfig.parse(List.of());

    private static BlockSnapshot solidDanger(Identifier id) {
        return new BlockSnapshot(id, Set.of(), false);
    }

    private static BlockSnapshot fallingDanger(Identifier id) {
        return new BlockSnapshot(id, Set.of(), true);
    }

    @Test
    void detectsOnlyUnsupportedFallingBlocks() {
        TestBlockAccess world = new TestBlockAccess();
        BlockPos unstableGravel = new BlockPos(1, 5, 0);
        BlockPos supportedGravel = new BlockPos(2, 5, 0);

        world.put(unstableGravel, fallingDanger(GRAVEL), true);
        world.put(supportedGravel, fallingDanger(GRAVEL), false);

        DangerSenseService service = new DangerSenseService(DIRECT_EXECUTOR);
        DangerSenseService.ScanResult result = service.get(0, new BlockPos(1, 5, 0), 5, world, DANGER_CONFIG,
                ORE_CONFIG);

        assertEquals(1, result.positions().size(), "Должен обнаружиться только гравий без опоры снизу");
        assertTrue(result.positions().contains(unstableGravel));
        assertFalse(result.positions().contains(supportedGravel));
    }

    @Test
    void mergesDifferentDangerTypesIntoSingleCluster() {
        TestBlockAccess world = new TestBlockAccess();
        BlockPos p1 = new BlockPos(0, 0, 0);
        BlockPos p2 = new BlockPos(1, 0, 0);
        BlockPos p3 = new BlockPos(1, 1, 0);

        world.put(p1, solidDanger(TNT), false);
        world.put(p2, solidDanger(COBWEB), false);
        world.put(p3, fallingDanger(GRAVEL), true);

        DangerSenseService service = new DangerSenseService(DIRECT_EXECUTOR);
        DangerSenseService.ScanResult result = service.get(0, BlockPos.ZERO, 5, world, DANGER_CONFIG, ORE_CONFIG);

        assertEquals(3, result.positions().size());
        assertEquals(1, result.clusters().size(), "Разные типы угроз должны сливаться в единый обезличенный кластер");
        assertEquals(Set.of(p1, p2, p3), result.clusters().get(0).blocks());
    }

    @Test
    void removeAndUpdateBlockMaintainClusterConsistency() {
        TestBlockAccess world = new TestBlockAccess();
        BlockPos p1 = new BlockPos(1, 0, 0);
        BlockPos p2 = new BlockPos(2, 0, 0);
        BlockPos p3 = new BlockPos(3, 0, 0);

        world.put(p1, solidDanger(COBWEB), false);
        world.put(p2, solidDanger(COBWEB), false);
        world.put(p3, solidDanger(COBWEB), false);

        DangerSenseService service = new DangerSenseService(DIRECT_EXECUTOR);
        service.get(0, BlockPos.ZERO, 5, world, DANGER_CONFIG, ORE_CONFIG);
        assertEquals(1, service.get(1, BlockPos.ZERO, 5, world, DANGER_CONFIG, ORE_CONFIG).clusters().size());

        service.removeBlock(p2);
        assertEquals(2, service.get(2, BlockPos.ZERO, 5, world, DANGER_CONFIG, ORE_CONFIG).clusters().size());

        service.updateBlock(p2, world, DANGER_CONFIG, ORE_CONFIG);
        assertEquals(1, service.get(3, BlockPos.ZERO, 5, world, DANGER_CONFIG, ORE_CONFIG).clusters().size());
    }

    static final class TestBlockAccess implements BlockAccess {
        private final Map<BlockPos, BlockSnapshot> blocks = new HashMap<>();
        private final Set<BlockPos> unsupported = new HashSet<>();

        void put(BlockPos pos, BlockSnapshot snapshot, boolean isUnsupportedBelow) {
            blocks.put(pos, snapshot);
            if (isUnsupportedBelow) {
                unsupported.add(pos);
            } else {
                unsupported.remove(pos);
            }
        }

        @Override
        public Optional<BlockSnapshot> sample(BlockPos pos) {
            return Optional.ofNullable(blocks.get(pos));
        }

        @Override
        public boolean isUnsupportedBelow(BlockPos pos) {
            return unsupported.contains(pos);
        }
    }
}
