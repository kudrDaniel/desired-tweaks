package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.OreHighlightConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Логика поиска подсвечиваемых блоков вокруг игрока.
 *
 * <p>Экземпляр — на игрока: кэш персонален и не разделяется.
 * Параметры кэша: TTL 20 тиков, сброс при смещении центра &gt; 8 блоков
 * либо при изменении радиуса.
 */
public final class OreHighlightService {

    /** Время жизни кэша в тиках. */
    static final int CACHE_TTL_TICKS = 20;

    /** Максимальное смещение центра, при котором кэш ещё считается валидным (в блоках). */
    static final int MAX_DRIFT_BLOCKS = 8;

    private static final long MAX_DRIFT_SQUARED = (long) MAX_DRIFT_BLOCKS * MAX_DRIFT_BLOCKS;

    /** Одна подсвечиваемая позиция с вычисленным цветом (ARGB, alpha = 0xFF). */
    public record Highlight(BlockPos pos, int color) {}

    private List<Highlight> cachedResult;
    private long cachedTick = Long.MIN_VALUE;
    private BlockPos cachedCenter;
    private int cachedRadius = -1;

    /**
     * Чистое сканирование без кэша. Обходит куб
     * {@code [center-r, center+r]} по всем осям.
     */
    public static List<Highlight> scan(BlockPos center, int radius, BlockAccess access, OreHighlightConfig config) {
        List<Highlight> result = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    Optional<BlockSnapshot> sample = access.sample(pos);
                    if (sample.isEmpty()) continue;
                    BlockSnapshot snapshot = sample.get();
                    config.resolveColor(snapshot.id(), snapshot.tags()::contains)
                            .ifPresent(color -> result.add(new Highlight(pos, color)));
                }
            }
        }
        return List.copyOf(result);
    }

    /**
     * Сканирование с кэшем. Возвращает закэшированный результат,
     * если он ещё актуален на тике {@code currentTick}; иначе пересчитывает.
     */
    public List<Highlight> get(long currentTick, BlockPos center, int radius, BlockAccess access, OreHighlightConfig config) {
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