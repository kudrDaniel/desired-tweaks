package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Реализация {@link BlockAccess} поверх {@link Level}.
 *
 * <p>Глазурь над ванильным API: registry-id блока + полный набор его тегов.
 * Никакой логики поиска/фильтрации здесь нет — она уже покрыта тестами
 * в {@link OreHighlightService}.
 *
 * <p>{@code Optional.empty()} возвращается для незагруженных чанков и для
 * блоков, отсутствующих в {@link BuiltInRegistries#BLOCK} (последнее —
 * теоретически невозможно для блока из мира, но defensive-проверка стоит одну строку).
 */
public final class LevelBlockAccess implements BlockAccess {

    private final Level level;

    public LevelBlockAccess(Level level) {
        this.level = level;
    }

    @Override
    public Optional<BlockSnapshot> sample(BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return Optional.empty();
        }
        Block block = level.getBlockState(pos).getBlock();
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        if (id == null) {
            return Optional.empty();
        }
        // В 26.2 Holder.tags() возвращает Stream<TagKey<Block>> — .stream() не нужен.
        Holder<Block> holder = BuiltInRegistries.BLOCK.wrapAsHolder(block);
        Set<Identifier> tags = holder.tags()
                .map(TagKey::location)
                .collect(Collectors.toUnmodifiableSet());
        return Optional.of(new BlockSnapshot(id, tags));
    }
}