package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Util;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.OreHighlightConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public final class OreHighlightService {
    private final Executor clusteringExecutor;

    public OreHighlightService() {
        this(Util.backgroundExecutor());
    }

    OreHighlightService(Executor clusteringExecutor) {
        this.clusteringExecutor = Objects.requireNonNull(clusteringExecutor, "clusteringExecutor");
    }

    static final int CACHE_TTL_TICKS = 20;
    static final int MAX_DRIFT_BLOCKS = 8;
    private static final long MAX_DRIFT_SQUARED = (long) MAX_DRIFT_BLOCKS * MAX_DRIFT_BLOCKS;
    private static final long TELEPORT_RESET_SQUARED = 128L * 128L;

    private static final long FRAME_SCAN_BUDGET_NANOS = 1_500_000L;

    private static final ScanResult EMPTY_RESULT = new ScanResult(List.of(), List.of());

    public record Highlight(BlockPos pos, int color) {
    }

    public record ScanResult(List<Highlight> highlights, List<OreCluster> clusters) {
    }

    private final AtomicReference<ScanResult> activeResult = new AtomicReference<>(EMPTY_RESULT);
    private final AtomicBoolean isClustering = new AtomicBoolean(false);
    private final AtomicInteger generation = new AtomicInteger(0);

    private BlockAccess.IncrementalScanner activeScanner = null;
    private List<Highlight> pendingHighlights = null;
    private int scanningGeneration = -1;

    private long lastCompletedTick = Long.MIN_VALUE;
    private BlockPos lastScanCenter;
    private int lastScanRadius = -1;
    private OreHighlightConfig lastConfig;

    public static ScanResult scan(BlockPos center, int radius, BlockAccess access, OreHighlightConfig config) {
        List<Highlight> result = new ArrayList<>();
        access.scanSphere(
                center,
                radius,
                snapshot -> config.resolveColor(snapshot.id(), snapshot.tags()::contains).isPresent(),
                (pos, snapshot) -> config.resolveColor(snapshot.id(), snapshot.tags()::contains)
                        .ifPresent(color -> result.add(new Highlight(pos, color))));
        List<Highlight> immutableHighlights = List.copyOf(result);
        List<OreCluster> clusters = OreClusterer.cluster(immutableHighlights);
        return new ScanResult(immutableHighlights, clusters);
    }

    public ScanResult get(long currentTick, BlockPos center, int radius, BlockAccess access,
            OreHighlightConfig config) {
        if (lastScanCenter != null && driftSquared(lastScanCenter, center) > TELEPORT_RESET_SQUARED) {
            invalidate();
        }

        boolean configChanged = lastConfig != config;
        if (configChanged) {
            lastConfig = config;
            generation.incrementAndGet();
            activeScanner = null;
            pendingHighlights = null;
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
                pendingHighlights = new ArrayList<>();
                activeScanner = access.createIncrementalScanner(
                        center,
                        radius,
                        snapshot -> config.resolveColor(snapshot.id(), snapshot.tags()::contains).isPresent());
            }
        }

        if (activeScanner != null) {
            if (scanningGeneration != generation.get()) {
                activeScanner = null;
                pendingHighlights = null;
            } else {
                long deadline = System.nanoTime() + FRAME_SCAN_BUDGET_NANOS;
                List<Highlight> buffer = pendingHighlights;

                boolean finished = activeScanner.step(deadline,
                        (pos, snapshot) -> config.resolveColor(snapshot.id(), snapshot.tags()::contains)
                                .ifPresent(color -> buffer.add(new Highlight(pos, color))));

                if (finished) {
                    activeScanner = null;
                    pendingHighlights = null;
                    lastCompletedTick = currentTick;

                    List<Highlight> immutableHighlights = List.copyOf(buffer);
                    int taskGeneration = scanningGeneration;

                    if (immutableHighlights.isEmpty()) {
                        if (generation.get() == taskGeneration) {
                            activeResult.set(EMPTY_RESULT);
                        }
                    } else if (isClustering.compareAndSet(false, true)) {
                        CompletableFuture
                                .supplyAsync(() -> OreClusterer.cluster(immutableHighlights), clusteringExecutor)
                                .whenComplete((clusters, throwable) -> {
                                    try {
                                        if (throwable != null) {
                                            DesiredTweaks.LOGGER.error("Failed to cluster ore highlights", throwable);
                                        }
                                        if (throwable == null && clusters != null
                                                && generation.get() == taskGeneration) {
                                            activeResult
                                                    .set(new ScanResult(immutableHighlights, List.copyOf(clusters)));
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
        pendingHighlights = null;
        lastScanCenter = null;
        lastCompletedTick = Long.MIN_VALUE;
    }

    private static long driftSquared(BlockPos a, BlockPos b) {
        long dx = (long) a.getX() - b.getX();
        long dy = (long) a.getY() - b.getY();
        long dz = (long) a.getZ() - b.getZ();
        return dx * dx + dy * dy + dz * dz;
    }

    public void removeBlock(BlockPos pos) {
        ScanResult current = activeResult.get();
        if (current.highlights().isEmpty())
            return;

        boolean exists = false;
        for (Highlight hl : current.highlights()) {
            if (hl.pos().equals(pos)) {
                exists = true;
                break;
            }
        }
        if (!exists)
            return;

        List<Highlight> updatedHighlights = current.highlights().stream()
                .filter(hl -> !hl.pos().equals(pos))
                .toList();

        List<OreCluster> updatedClusters = new ArrayList<>(current.clusters().size());
        for (OreCluster cluster : current.clusters()) {
            if (!cluster.blocks().contains(pos)) {
                updatedClusters.add(cluster);
            } else if (cluster.blocks().size() > 1) {
                List<Highlight> clusterHighlights = cluster.blocks().stream()
                        .filter(p -> !p.equals(pos))
                        .map(p -> new Highlight(p, cluster.color()))
                        .toList();
                updatedClusters.addAll(OreClusterer.cluster(clusterHighlights));
            }
        }

        generation.incrementAndGet();
        activeResult.set(new ScanResult(updatedHighlights, List.copyOf(updatedClusters)));
    }

    public void updateBlock(BlockPos pos, BlockAccess access, OreHighlightConfig config) {
        if (lastScanCenter == null || lastScanRadius < 0)
            return;
        if (driftSquared(lastScanCenter, pos) > (long) lastScanRadius * lastScanRadius)
            return;

        var resolvedColor = access.sample(pos)
                .flatMap(snap -> config.resolveColor(snap.id(), snap.tags()::contains));

        if (resolvedColor.isEmpty()) {
            removeBlock(pos);
            return;
        }

        int color = resolvedColor.get();
        ScanResult current = activeResult.get();

        for (Highlight hl : current.highlights()) {
            if (hl.pos().equals(pos) && hl.color() == color) {
                return;
            }
        }

        List<Highlight> updatedHighlights = new ArrayList<>(current.highlights().size() + 1);
        for (Highlight hl : current.highlights()) {
            if (!hl.pos().equals(pos)) {
                updatedHighlights.add(hl);
            }
        }
        updatedHighlights.add(new Highlight(pos.immutable(), color));

        List<Highlight> immutableHighlights = List.copyOf(updatedHighlights);
        int newGen = generation.incrementAndGet();

        List<OreCluster> instantClusters = new ArrayList<>(current.clusters());
        instantClusters.addAll(OreClusterer.cluster(List.of(new Highlight(pos.immutable(), color))));
        activeResult.set(new ScanResult(immutableHighlights, List.copyOf(instantClusters)));

        if (isClustering.compareAndSet(false, true)) {
            CompletableFuture.supplyAsync(() -> OreClusterer.cluster(immutableHighlights), clusteringExecutor)
                    .whenComplete((clusters, throwable) -> {
                        try {
                            if (throwable != null) {
                                DesiredTweaks.LOGGER.error("Failed to cluster ore highlights", throwable);
                            }

                            if (throwable == null && clusters != null && generation.get() == newGen) {
                                activeResult.set(new ScanResult(immutableHighlights, List.copyOf(clusters)));
                            }
                        } finally {
                            isClustering.set(false);
                        }
                    });
        }
    }
}
