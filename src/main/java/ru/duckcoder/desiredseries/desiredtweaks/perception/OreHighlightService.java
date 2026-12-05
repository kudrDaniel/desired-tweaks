package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Util;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.OreHighlightConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public final class OreHighlightService {
    static final int CACHE_TTL_TICKS = 20;
    static final int MAX_DRIFT_BLOCKS = 8;
    private static final long MAX_DRIFT_SQUARED = (long) MAX_DRIFT_BLOCKS * MAX_DRIFT_BLOCKS;
    private static final long TELEPORT_RESET_SQUARED = 128L * 128L;

    private static final ScanResult EMPTY_RESULT = new ScanResult(List.of(), List.of());

    public record Highlight(BlockPos pos, int color) {}

    public record ScanResult(List<Highlight> highlights, List<OreCluster> clusters) {}

    private final AtomicReference<ScanResult> activeResult = new AtomicReference<>(EMPTY_RESULT);
    private final AtomicBoolean isClustering = new AtomicBoolean(false);
    private final AtomicInteger generation = new AtomicInteger(0);

    private long lastScheduledTick = Long.MIN_VALUE;
    private BlockPos lastScheduledCenter;
    private int lastScheduledRadius = -1;
    private OreHighlightConfig lastConfig;

    public static ScanResult scan(BlockPos center, int radius, BlockAccess access, OreHighlightConfig config) {
        List<Highlight> immutableHighlights = collectHighlights(center, radius, access, config);
        List<OreCluster> clusters = OreClusterer.cluster(immutableHighlights);
        return new ScanResult(immutableHighlights, clusters);
    }

    private static List<Highlight> collectHighlights(BlockPos center, int radius, BlockAccess access, OreHighlightConfig config) {
        List<Highlight> result = new ArrayList<>();
        access.scanSphere(
                center,
                radius,
                snapshot -> config.resolveColor(snapshot.id(), snapshot.tags()::contains).isPresent(),
                (pos, snapshot) -> config.resolveColor(snapshot.id(), snapshot.tags()::contains)
                        .ifPresent(color -> result.add(new Highlight(pos, color)))
        );
        return List.copyOf(result);
    }

    public ScanResult get(long currentTick, BlockPos center, int radius, BlockAccess access, OreHighlightConfig config) {
        if (lastScheduledCenter != null && driftSquared(lastScheduledCenter, center) > TELEPORT_RESET_SQUARED) {
            invalidate();
        }

        boolean configChanged = lastConfig != config;
        if (configChanged) {
            lastConfig = config;
            generation.incrementAndGet();
        }

        boolean needsRefresh = configChanged
                || lastScheduledCenter == null
                || lastScheduledRadius != radius
                || (currentTick - lastScheduledTick) >= CACHE_TTL_TICKS
                || driftSquared(lastScheduledCenter, center) > MAX_DRIFT_SQUARED;

        if (needsRefresh && isClustering.compareAndSet(false, true)) {
            lastScheduledTick = currentTick;
            lastScheduledCenter = center;
            lastScheduledRadius = radius;

            int taskGeneration = generation.get();
            List<Highlight> immutableHighlights = collectHighlights(center, radius, access, config);

            if (immutableHighlights.isEmpty()) {
                if (generation.get() == taskGeneration) {
                    activeResult.set(EMPTY_RESULT);
                }
                isClustering.set(false);
            } else {
                CompletableFuture.supplyAsync(() -> OreClusterer.cluster(immutableHighlights), Util.backgroundExecutor())
                        .whenComplete((clusters, throwable) -> {
                            try {
                                if (throwable == null && clusters != null && generation.get() == taskGeneration) {
                                    activeResult.set(new ScanResult(immutableHighlights, List.copyOf(clusters)));
                                }
                            } finally {
                                isClustering.set(false);
                            }
                        });
            }
        }

        return activeResult.get();
    }

    public void invalidate() {
        generation.incrementAndGet();
        activeResult.set(EMPTY_RESULT);
        lastScheduledCenter = null;
        lastScheduledTick = Long.MIN_VALUE;
    }

    private static long driftSquared(BlockPos a, BlockPos b) {
        long dx = (long) a.getX() - b.getX();
        long dy = (long) a.getY() - b.getY();
        long dz = (long) a.getZ() - b.getZ();
        return dx * dx + dy * dy + dz * dz;
    }
}
