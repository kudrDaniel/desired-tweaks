package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

public interface BlockAccess {
    Optional<BlockSnapshot> sample(BlockPos pos);

    @FunctionalInterface
    interface IncrementalScanner {
        boolean step(long deadlineNanos, BiConsumer<BlockPos, BlockSnapshot> consumer);
    }

    default IncrementalScanner createIncrementalScanner(BlockPos center, int radius, Predicate<BlockSnapshot> filter) {
        return (deadlineNanos, consumer) -> {
            scanSphere(center, radius, filter, consumer);
            return true;
        };
    }

    default void scanSphere(BlockPos center, int radius, Predicate<BlockSnapshot> filter,
            BiConsumer<BlockPos, BlockSnapshot> consumer) {
        int rSq = radius * radius;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > rSq)
                        continue;

                    BlockPos pos = center.offset(dx, dy, dz);
                    sample(pos).ifPresent(snapshot -> {
                        if (filter.test(snapshot)) {
                            consumer.accept(pos, snapshot);
                        }
                    });
                }
            }
        }
    }

    default boolean isUnsupportedBelow(BlockPos pos) {
        return true;
    }
}
