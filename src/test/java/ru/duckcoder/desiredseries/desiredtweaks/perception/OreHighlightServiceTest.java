package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import ru.duckcoder.desiredseries.desiredtweaks.perception.OreHighlightService.ScanResult;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.OreHighlightConfig;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class OreHighlightServiceTest {
    private static final Identifier DIAMOND_ORE = Identifier.parse("minecraft:diamond_ore");
    private static final Identifier IRON_ORE = Identifier.parse("minecraft:iron_ore");
    private static final Identifier STONE = Identifier.parse("minecraft:stone");
    private static final Identifier ORE_TAG = Identifier.parse("minecraft:ores");

    private static final OreHighlightConfig CONFIG = OreHighlightConfig.parse(List.of(
            "name=ores; tag=#minecraft:ores; color=#FFFFFF",
            "name=diamond; parent=ores; id=minecraft:diamond_ore; color=#4AEDD9"));

    private static BlockSnapshot ore(Identifier id) {
        return new BlockSnapshot(id, Set.of(ORE_TAG));
    }

    private static BlockSnapshot stone() {
        return new BlockSnapshot(STONE, Set.of());
    }

    private static final java.util.concurrent.Executor DIRECT_EXECUTOR = task -> {
        if (task != null) {
            task.run();
        }
    };

    @Test
    void findsOresWithinRadius() {
        MapBlockAccess map = new MapBlockAccess();
        BlockPos center = new BlockPos(0, 0, 0);
        map.put(new BlockPos(1, 0, 0), ore(DIAMOND_ORE));
        map.put(new BlockPos(0, 2, 0), ore(IRON_ORE));

        ScanResult result = OreHighlightService.scan(center, 4, map, CONFIG);

        assertEquals(2, result.highlights().size());
        assertTrue(result.highlights().stream().anyMatch(h -> h.color() == 0xFF4AEDD9), "diamond color");
        assertTrue(result.highlights().stream().anyMatch(h -> h.color() == 0xFFFFFFFF), "iron inherits parent color");
    }

    @Test
    void filtersOutNonOreBlocks() {
        MapBlockAccess map = new MapBlockAccess();
        BlockPos center = new BlockPos(0, 0, 0);
        map.put(new BlockPos(1, 0, 0), stone());
        map.put(new BlockPos(2, 0, 0), ore(DIAMOND_ORE));

        ScanResult result = OreHighlightService.scan(center, 4, map, CONFIG);

        assertEquals(1, result.highlights().size());
        assertEquals(new BlockPos(2, 0, 0), result.highlights().get(0).pos());
    }

    @Test
    void skipsUnloadedChunks() {
        MapBlockAccess map = new MapBlockAccess();
        BlockPos center = new BlockPos(0, 0, 0);
        map.put(new BlockPos(1, 0, 0), ore(DIAMOND_ORE));

        ScanResult result = OreHighlightService.scan(center, 4, map, CONFIG);

        assertEquals(1, result.highlights().size());
        assertEquals(new BlockPos(1, 0, 0), result.highlights().get(0).pos());
    }

    @Test
    void excludesBlocksOutsideRadius() {
        MapBlockAccess map = new MapBlockAccess();
        BlockPos center = new BlockPos(0, 0, 0);
        map.put(new BlockPos(3, 0, 0), ore(DIAMOND_ORE));
        map.put(new BlockPos(10, 0, 0), ore(DIAMOND_ORE));

        ScanResult result = OreHighlightService.scan(center, 4, map, CONFIG);

        assertEquals(1, result.highlights().size());
        assertEquals(new BlockPos(3, 0, 0), result.highlights().get(0).pos());
    }

    @Test
    void cacheHitDoesNotCallAccessAgain() {
        MapBlockAccess map = new MapBlockAccess();
        map.put(new BlockPos(1, 0, 0), ore(DIAMOND_ORE));
        CountingBlockAccess counting = new CountingBlockAccess(map);
        OreHighlightService service = new OreHighlightService();

        service.get(0, BlockPos.ZERO, 4, counting, CONFIG);
        int firstCalls = counting.calls;
        service.get(5, BlockPos.ZERO, 4, counting, CONFIG);

        assertEquals(firstCalls, counting.calls, "cache hit should not rescan");
    }

    @Test
    void cacheRefreshesAfterTtl() {
        MapBlockAccess map = new MapBlockAccess();
        map.put(new BlockPos(1, 0, 0), ore(DIAMOND_ORE));
        CountingBlockAccess counting = new CountingBlockAccess(map);
        OreHighlightService service = new OreHighlightService(DIRECT_EXECUTOR);

        service.get(0, BlockPos.ZERO, 4, counting, CONFIG);
        int firstCalls = counting.calls;
        service.get(20, BlockPos.ZERO, 4, counting, CONFIG);

        assertTrue(counting.calls > firstCalls, "cache should refresh after TTL");
    }

    @Test
    void cacheInvalidatesOnLargeDrift() {
        MapBlockAccess map = new MapBlockAccess();
        map.put(new BlockPos(1, 0, 0), ore(DIAMOND_ORE));
        CountingBlockAccess counting = new CountingBlockAccess(map);
        OreHighlightService service = new OreHighlightService(DIRECT_EXECUTOR);

        service.get(0, BlockPos.ZERO, 4, counting, CONFIG);
        int firstCalls = counting.calls;
        service.get(5, new BlockPos(20, 0, 0), 4, counting, CONFIG);

        assertTrue(counting.calls > firstCalls, "cache should invalidate on large drift");
    }

    @Test
    void buildsClustersSynchronouslyWithDirectExecutor() {
        MapBlockAccess map = new MapBlockAccess();
        map.put(new BlockPos(1, 0, 0), ore(DIAMOND_ORE));
        map.put(new BlockPos(2, 0, 0), ore(DIAMOND_ORE));
        OreHighlightService service = new OreHighlightService(DIRECT_EXECUTOR);

        ScanResult result = service.get(0, BlockPos.ZERO, 4, map, CONFIG);

        assertEquals(2, result.highlights().size());
        assertEquals(1, result.clusters().size(), "adjacent ores should immediately merge into a single cluster.");
    }

    @Test
    void removeBlockSplitsOrRemovesClusterImmediately() {
        MapBlockAccess map = new MapBlockAccess();
        BlockPos p1 = new BlockPos(1, 0, 0);
        BlockPos p2 = new BlockPos(2, 0, 0);
        BlockPos p3 = new BlockPos(3, 0, 0);
        map.put(p1, ore(DIAMOND_ORE));
        map.put(p2, ore(DIAMOND_ORE));
        map.put(p3, ore(DIAMOND_ORE));

        OreHighlightService service = new OreHighlightService(DIRECT_EXECUTOR);
        service.get(0, BlockPos.ZERO, 5, map, CONFIG);
        assertEquals(1, service.get(1, BlockPos.ZERO, 5, map, CONFIG).clusters().size());

        service.removeBlock(p2);

        ScanResult afterSplit = service.get(2, BlockPos.ZERO, 5, map, CONFIG);
        assertEquals(2, afterSplit.highlights().size());
        assertEquals(2, afterSplit.clusters().size(),
                "after digging out the central block, the cluster should split into two");
    }

    @Test
    void updateBlockMergesAdjacentOresIntoSingleCluster() {
        MapBlockAccess map = new MapBlockAccess();
        BlockPos p1 = new BlockPos(1, 0, 0);
        BlockPos p2 = new BlockPos(2, 0, 0);
        map.put(p1, ore(DIAMOND_ORE));

        OreHighlightService service = new OreHighlightService(DIRECT_EXECUTOR);
        service.get(0, BlockPos.ZERO, 4, map, CONFIG);
        assertEquals(1, service.get(1, BlockPos.ZERO, 4, map, CONFIG).clusters().size());

        map.put(p2, ore(DIAMOND_ORE));
        service.updateBlock(p2, map, CONFIG);

        ScanResult afterUpdate = service.get(2, BlockPos.ZERO, 4, map, CONFIG);
        assertEquals(2, afterUpdate.highlights().size());
        assertEquals(1, afterUpdate.clusters().size(), "the new adjacent block must merge with the existing cluster.");
    }

    static final class MapBlockAccess implements BlockAccess {
        private final Map<BlockPos, BlockSnapshot> data = new HashMap<>();

        void put(BlockPos pos, BlockSnapshot snapshot) {
            data.put(pos, snapshot);
        }

        @Override
        public Optional<BlockSnapshot> sample(BlockPos pos) {
            return Optional.ofNullable(data.get(pos));
        }
    }

    static final class CountingBlockAccess implements BlockAccess {
        private final BlockAccess delegate;
        int calls;

        CountingBlockAccess(BlockAccess delegate) {
            this.delegate = delegate;
        }

        @Override
        public Optional<BlockSnapshot> sample(BlockPos pos) {
            calls++;
            return delegate.sample(pos);
        }
    }
}