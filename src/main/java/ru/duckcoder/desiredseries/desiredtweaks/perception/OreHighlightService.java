package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.OreHighlightConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class OreHighlightService {

    static final int CACHE_TTL_TICKS = 20;
    static final int MAX_DRIFT_BLOCKS = 8;
    private static final long MAX_DRIFT_SQUARED = (long) MAX_DRIFT_BLOCKS * MAX_DRIFT_BLOCKS;

    public record Highlight(BlockPos pos, int color) {}
    
    // Новый рекорд: сразу храним и блоки, и готовые кластеры
    public record ScanResult(List<Highlight> highlights, List<OreCluster> clusters) {}

    private ScanResult cachedResult;
    private long cachedTick = Long.MIN_VALUE;
    private BlockPos cachedCenter;
    private int cachedRadius = -1;

    public static ScanResult scan(BlockPos center, int radius, BlockAccess access, OreHighlightConfig config) {
        List<Highlight> result = new ArrayList<>();
        int rSq = radius * radius; // Оптимизация: сфера вместо куба
        
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > rSq) continue; // Отсекаем углы
                    
                    BlockPos pos = center.offset(dx, dy, dz);
                    Optional<BlockSnapshot> sample = access.sample(pos);
                    if (sample.isEmpty()) continue;
                    BlockSnapshot snapshot = sample.get();
                    config.resolveColor(snapshot.id(), snapshot.tags()::contains)
                            .ifPresent(color -> result.add(new Highlight(pos, color)));
                }
            }
        }
        
        List<Highlight> immutableHighlights = List.copyOf(result);
        List<OreCluster> clusters = OreClusterer.cluster(immutableHighlights);
        return new ScanResult(immutableHighlights, clusters);
    }

    public ScanResult get(long currentTick, BlockPos center, int radius, BlockAccess access, OreHighlightConfig config) {
        boolean valid = cachedResult != null
                && cachedRadius == radius
                && (currentTick - cachedTick) < CACHE_TTL_TICKS
                && driftSquared(cachedCenter, center) <= MAX_DRIFT_SQUARED;
                
        if (!valid) {
            cachedResult = scan(center, radius, access, config);
            cachedTick = currentTick;
            cachedCenter = center;
            cachedRadius = radius;
        }
        return cachedResult;
    }

    private static long driftSquared(BlockPos a, BlockPos b) {
        long dx = (long) a.getX() - b.getX();
        long dy = (long) a.getY() - b.getY();
        long dz = (long) a.getZ() - b.getZ();
        return dx * dx + dy * dy + dz * dz;
    }
}