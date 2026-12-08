package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class LevelBlockAccess implements BlockAccess {
    private static final Map<Block, BlockSnapshot> SNAPSHOT_CACHE = new ConcurrentHashMap<>();

    private final Level level;

    public LevelBlockAccess(Level level) {
        this.level = level;
    }

    private static BlockSnapshot getOrCreateSnapshot(Block block) {
        return SNAPSHOT_CACHE.computeIfAbsent(block, b -> {
            Identifier id = BuiltInRegistries.BLOCK.getKey(b);
            Holder<Block> holder = BuiltInRegistries.BLOCK.wrapAsHolder(b);
            Set<Identifier> tags = holder.tags()
                    .map(tag -> tag.location())
                    .collect(Collectors.toUnmodifiableSet());
            return new BlockSnapshot(id, tags, b instanceof FallingBlock);
        });
    }

    public static void clearSnapshotCache() {
        SNAPSHOT_CACHE.clear();
    }

    @Override
    public Optional<BlockSnapshot> sample(BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return Optional.empty();
        }
        Block block = level.getBlockState(pos).getBlock();
        return Optional.of(getOrCreateSnapshot(block));
    }

    @Override
    public IncrementalScanner createIncrementalScanner(BlockPos center, int radius, Predicate<BlockSnapshot> filter) {
        int minX = center.getX() - radius;
        int maxX = center.getX() + radius;
        int minY = Math.max(level.getMinY(), center.getY() - radius);
        int maxY = Math.min(level.getMaxY() - 1, center.getY() + radius);
        int minZ = center.getZ() - radius;
        int maxZ = center.getZ() + radius;

        if (minY > maxY) {
            return (deadlineNanos, consumer) -> true;
        }

        int minChunkX = SectionPos.blockToSectionCoord(minX);
        int maxChunkX = SectionPos.blockToSectionCoord(maxX);
        int minChunkZ = SectionPos.blockToSectionCoord(minZ);
        int maxChunkZ = SectionPos.blockToSectionCoord(maxZ);

        int minSectionIndex = level.getSectionIndex(minY);
        int maxSectionIndex = level.getSectionIndex(maxY);
        int rSq = radius * radius;

        Predicate<BlockState> statePredicate = state -> !state.isAir()
                && filter.test(getOrCreateSnapshot(state.getBlock()));

        return new IncrementalScanner() {
            private int cx = minChunkX;
            private int cz = minChunkZ;
            private int secIdx = minSectionIndex;

            @Override
            public boolean step(long deadlineNanos, BiConsumer<BlockPos, BlockSnapshot> consumer) {
                while (cx <= maxChunkX) {
                    while (cz <= maxChunkZ) {
                        if (!level.hasChunk(cx, cz)
                                || !(level.getChunk(cx, cz, ChunkStatus.FULL, false) instanceof LevelChunk chunk)) {
                            cz++;
                            secIdx = minSectionIndex;
                            continue;
                        }

                        LevelChunkSection[] sections = chunk.getSections();
                        int chunkStartX = SectionPos.sectionToBlockCoord(cx);
                        int chunkStartZ = SectionPos.sectionToBlockCoord(cz);

                        int localStartX = Math.max(0, minX - chunkStartX);
                        int localEndX = Math.min(15, maxX - chunkStartX);
                        int localStartZ = Math.max(0, minZ - chunkStartZ);
                        int localEndZ = Math.min(15, maxZ - chunkStartZ);

                        while (secIdx <= maxSectionIndex) {
                            if (secIdx >= 0 && secIdx < sections.length) {
                                LevelChunkSection section = sections[secIdx];
                                if (section != null && !section.hasOnlyAir() && section.maybeHas(statePredicate)) {
                                    int sectionStartY = level.getSectionYFromSectionIndex(secIdx) << 4;
                                    int localStartY = Math.max(0, minY - sectionStartY);
                                    int localEndY = Math.min(15, maxY - sectionStartY);

                                    for (int lx = localStartX; lx <= localEndX; lx++) {
                                        int worldX = chunkStartX + lx;
                                        int dx = worldX - center.getX();
                                        int dxSq = dx * dx;

                                        for (int lz = localStartZ; lz <= localEndZ; lz++) {
                                            int worldZ = chunkStartZ + lz;
                                            int dz = worldZ - center.getZ();
                                            int dxzSq = dxSq + dz * dz;
                                            if (dxzSq > rSq)
                                                continue;

                                            for (int ly = localStartY; ly <= localEndY; ly++) {
                                                int worldY = sectionStartY + ly;
                                                int dy = worldY - center.getY();
                                                if (dxzSq + dy * dy > rSq)
                                                    continue;

                                                BlockState state = section.getBlockState(lx, ly, lz);
                                                if (state.isAir())
                                                    continue;

                                                BlockSnapshot snapshot = getOrCreateSnapshot(state.getBlock());
                                                if (filter.test(snapshot)) {
                                                    consumer.accept(new BlockPos(worldX, worldY, worldZ), snapshot);
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            secIdx++;
                            if (System.nanoTime() >= deadlineNanos) {
                                return false;
                            }
                        }

                        cz++;
                        secIdx = minSectionIndex;
                    }

                    cx++;
                    cz = minChunkZ;
                    secIdx = minSectionIndex;
                }

                return true;
            }
        };
    }

    @Override
    public void scanSphere(BlockPos center, int radius, Predicate<BlockSnapshot> filter,
            BiConsumer<BlockPos, BlockSnapshot> consumer) {
        createIncrementalScanner(center, radius, filter).step(Long.MAX_VALUE, consumer);
    }

    @Override
    public boolean isUnsupportedBelow(BlockPos pos) {
        BlockPos below = pos.below();
        if (!level.isLoaded(below)) {
            return false;
        }
        BlockState belowState = level.getBlockState(below);
        return belowState.canBeReplaced() || belowState.is(Blocks.POWDER_SNOW);
    }
}
