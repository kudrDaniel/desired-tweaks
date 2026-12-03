package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;

import java.util.Optional;

/**
 * Абстракция над миром: возвращает снимок блока в позиции,
 * либо {@link Optional#empty()} если позиция недоступна
 * (незагруженный чанк, за пределами мира и т.п.).
 *
 * <p>Реализация поверх {@code Level} — в интеграционном слое;
 * в тестах — тривиальная {@code Map}.
 */
public interface BlockAccess {
    Optional<BlockSnapshot> sample(BlockPos pos);
}