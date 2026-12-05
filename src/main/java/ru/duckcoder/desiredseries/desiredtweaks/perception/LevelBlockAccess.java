package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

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
        Holder<Block> holder = BuiltInRegistries.BLOCK.wrapAsHolder(block);
        Set<Identifier> tags = holder.tags()
                .map(tag -> tag.location())
                .collect(Collectors.toUnmodifiableSet());
        return Optional.of(new BlockSnapshot(id, tags));
    }
}