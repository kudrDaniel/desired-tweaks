package ru.duckcoder.desiredseries.desiredtweaks.perception;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Объединённая группа соседних руд одного цвета.
 *
 * @param origin начальная точка (минимум по X, Y, Z), от которой строится PoseStack
 * @param shape  объединённый VoxelShape (относительно origin)
 * @param color  цвет контура (ARGB)
 */
public record OreCluster(BlockPos origin, VoxelShape shape, int color, Set<BlockPos> blocks) {}