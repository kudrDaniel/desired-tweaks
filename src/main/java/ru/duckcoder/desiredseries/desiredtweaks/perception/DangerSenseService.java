package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Util;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.DangerSenseConfig;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.OreHighlightConfig;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public final class DangerSenseService {
    static final int CACHE_TTL_TICKS = 40;
    static final int MAX_DRIFT_BLOCKS = 8;
    private static final long MAX_DRIFT_SQUARED = (long) MAX_DRIFT_BLOCKS * MAX_DRIFT_BLOCKS;
    private static final long TELEPORT_RESET_SQUARED = 128L * 128L;
    private static final long FRAME_SCAN_BUDGET_NANOS = 1_500_000L;

    private static final ScanResult EMPTY_RESULT = new ScanResult(Set.of(), List.of());

    public record ScanResult(Set<BlockPos> positions, List<DangerCluster> clusters) {
    }

    private final Executor clusteringExecutor;
    private final AtomicReference<ScanResult> activeResult = new AtomicReference<>(EMPTY_RESULT);
    private final AtomicBoolean isClustering = new AtomicBoolean(false);
    private final AtomicInteger generation = new AtomicInteger(0);

    private BlockAccess.IncrementalScanner activeScanner = null;
    private Set<BlockPos> pendingPositions = null;
    private int scanningGeneration = -1;
    private int scanTicksElapsed = 0;

    private long lastCompletedTick = Long.MIN_VALUE;
    private BlockPos lastScanCenter;
    private int lastScanRadius = -1;
    private DangerSenseConfig lastDangerConfig;
    private OreHighlightConfig lastOreConfig;

    public DangerSenseService() {
        this(Util.backgroundExecutor());
    }

    DangerSenseService(Executor clusteringExecutor) {
        this.clusteringExecutor = Objects.requireNonNull(clusteringExecutor, "clusteringExecutor");
    }

    public static boolean isDangerousBlock(BlockPos pos, BlockSnapshot snapshot, BlockAccess access,
            DangerSenseConfig dangerConfig, OreHighlightConfig oreConfig) {
        if (!dangerConfig.matches(snapshot.id(), snapshot.tags()::contains, oreConfig)) {
            return false;
        }
        if (snapshot.falling() && !access.isUnsupportedBelow(pos)) {
            return false;
        }
        return true;
    }

    public ScanResult get(long currentTick, BlockPos center, int radius, BlockAccess access,
            DangerSenseConfig dangerConfig, OreHighlightConfig oreConfig) {
        if (lastScanCenter != null && driftSquared(lastScanCenter, center) > TELEPORT_RESET_SQUARED) {
            invalidate();
        }

        boolean configChanged = lastDangerConfig != dangerConfig || lastOreConfig != oreConfig;
        if (configChanged) {
            lastDangerConfig = dangerConfig;
            lastOreConfig = oreConfig;
            generation.incrementAndGet();
            activeScanner = null;
            pendingPositions = null;
        }

        if (activeScanner == null && !isClustering.get()) {
            boolean needsRefresh = configChanged
                    || lastScanCenter == null
                    || lastScanRadius != radius
                    || (currentTick - lastCompletedTick) >= CACHE_TTL_TICKS
                    || driftSquared(lastScanCenter, center) > MAX_DRIFT_SQUARED;

            if (needsRefresh) {
                lastScanCenter = center;
                lastScanRadius = radius;
                scanningGeneration = generation.get();
                pendingPositions = new HashSet<>();
                activeScanner = access.createIncrementalScanner(
                        center,
                        radius,
                        snapshot -> dangerConfig.matches(snapshot.id(), snapshot.tags()::contains, oreConfig));
                scanTicksElapsed = 0;
            }
        }

        if (activeScanner != null) {
            if (scanningGeneration != generation.get()) {
                activeScanner = null;
                pendingPositions = null;
            } else {
                long deadline = System.nanoTime() + FRAME_SCAN_BUDGET_NANOS;
                Set<BlockPos> buffer = pendingPositions;
                scanTicksElapsed++;

                boolean finished = activeScanner.step(deadline, (pos, snapshot) -> {
                    if (!snapshot.falling() || access.isUnsupportedBelow(pos)) {
                        buffer.add(pos.immutable());
                    }
                });

                boolean shouldPublishPartial = !finished && (scanTicksElapsed % 4 == 0) && !buffer.isEmpty();

                if (finished || shouldPublishPartial) {
                    int taskGeneration = scanningGeneration;

                    if (finished) {
                        activeScanner = null;
                        pendingPositions = null;
                        lastCompletedTick = currentTick;
                    }

                    if (buffer.isEmpty()) {
                        if (finished && generation.get() == taskGeneration) {
                            activeResult.set(EMPTY_RESULT);
                        }
                    } else if (isClustering.compareAndSet(false, true)) {
                        final List<BlockPos> snapshotList = finished ? null : new ArrayList<>(buffer);
                        final Set<BlockPos> finalBuffer = finished ? buffer : null;

                        CompletableFuture
                                .supplyAsync(() -> {
                                    Set<BlockPos> immutablePositions = finalBuffer != null
                                            ? Set.copyOf(finalBuffer)
                                            : Set.copyOf(snapshotList);
                                    List<DangerCluster> clusters = DangerClusterer.cluster(immutablePositions);
                                    return new ScanResult(immutablePositions, List.copyOf(clusters));
                                }, clusteringExecutor)
                                .whenComplete((scanResult, throwable) -> {
                                    try {
                                        if (throwable == null && scanResult != null
                                                && generation.get() == taskGeneration) {
                                            activeResult.set(scanResult);
                                        }
                                    } finally {
                                        isClustering.set(false);
                                    }
                                });
                    }
                }
            }
        }

        return activeResult.get();
    }

    public void invalidate() {
        generation.incrementAndGet();
        activeResult.set(EMPTY_RESULT);
        activeScanner = null;
        pendingPositions = null;
        lastScanCenter = null;
        lastCompletedTick = Long.MIN_VALUE;
        scanTicksElapsed = 0;
    }

    public void removeBlock(BlockPos pos) {
        ScanResult current = activeResult.get();
        if (!current.positions().contains(pos)) {
            return;
        }

        Set<BlockPos> updatedPositions = new HashSet<>(current.positions());
        updatedPositions.remove(pos);

        List<DangerCluster> updatedClusters = new ArrayList<>(current.clusters().size());
        for (DangerCluster cluster : current.clusters()) {
            if (!cluster.blocks().contains(pos)) {
                updatedClusters.add(cluster);
            } else if (cluster.blocks().size() > 1) {
                Set<BlockPos> remaining = new HashSet<>(cluster.blocks());
                remaining.remove(pos);
                updatedClusters.addAll(DangerClusterer.cluster(remaining));
            }
        }

        generation.incrementAndGet();
        activeResult.set(new ScanResult(Set.copyOf(updatedPositions), List.copyOf(updatedClusters)));
    }

    public void updateBlock(BlockPos pos, BlockAccess access,
            DangerSenseConfig dangerConfig, OreHighlightConfig oreConfig) {
        if (lastScanCenter == null || lastScanRadius < 0) {
            return;
        }
        if (driftSquared(lastScanCenter, pos) > (long) lastScanRadius * lastScanRadius) {
            return;
        }

        boolean dangerous = access.sample(pos)
                .map(snap -> isDangerousBlock(pos, snap, access, dangerConfig, oreConfig))
                .orElse(false);

        if (!dangerous) {
            removeBlock(pos);
            return;
        }

        ScanResult current = activeResult.get();
        if (current.positions().contains(pos)) {
            return;
        }

        Set<BlockPos> updatedPositions = new HashSet<>(current.positions());
        BlockPos immutablePos = pos.immutable();
        updatedPositions.add(immutablePos);

        Set<BlockPos> immutableSet = Set.copyOf(updatedPositions);
        int newGen = generation.incrementAndGet();

        List<DangerCluster> instantClusters = new ArrayList<>(current.clusters());
        instantClusters.addAll(DangerClusterer.cluster(Set.of(immutablePos)));
        activeResult.set(new ScanResult(immutableSet, List.copyOf(instantClusters)));

        if (isClustering.compareAndSet(false, true)) {
            CompletableFuture
                    .supplyAsync(() -> DangerClusterer.cluster(immutableSet), clusteringExecutor)
                    .whenComplete((clusters, throwable) -> {
                        try {
                            if (throwable == null && clusters != null && generation.get() == newGen) {
                                activeResult.set(new ScanResult(immutableSet, List.copyOf(clusters)));
                            }
                        } finally {
                            isClustering.set(false);
                        }
                    });
        }
    }

    private static long driftSquared(BlockPos a, BlockPos b) {
        long dx = (long) a.getX() - b.getX();
        long dy = (long) a.getY() - b.getY();
        long dz = (long) a.getZ() - b.getZ();
        return dx * dx + dy * dy + dz * dz;
    }
}
