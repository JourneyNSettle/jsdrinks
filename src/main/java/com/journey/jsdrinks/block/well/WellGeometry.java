package com.journey.jsdrinks.block.well;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public final class WellGeometry {
    private WellGeometry() {}

    public static List<BlockPos> partPositions(BlockPos master, Direction facing) {
        List<BlockPos> positions = new ArrayList<>(17);
        for (int y = 0; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (x == 0 && y == 0 && z == 0) {
                        continue;
                    }
                if (y == 1 && (x == 0 || z == 0)) {
                    continue;
                }
                    positions.add(master.offset(x, y, z));
                }
            }
        }
        return positions;
    }

    /** The 1x1 pit is the column under the center block. */
    public static Column shaftColumn(BlockPos master) {
        return new Column(master.getX(), master.getZ());
    }

    public static List<Column> columns(BlockPos master, Direction facing) {
        return List.of(shaftColumn(master));
    }

    public static List<BlockPos> walls(BlockPos master, Direction facing, int y) {
        List<BlockPos> walls = new ArrayList<>(4);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            walls.add(new BlockPos(master.getX() + side.getStepX(), y, master.getZ() + side.getStepZ()));
        }
        return walls;
    }

    public static boolean canPlace(BlockGetter level, BlockPos master, Direction facing) {
        if (outside(level, master) || !level.getBlockState(master).canBeReplaced()) {
            return false;
        }
        for (BlockPos part : partPositions(master, facing)) {
            if (outside(level, part) || !level.getBlockState(part).canBeReplaced()) {
                return false;
            }
        }
        return true;
    }

    public static BlockPos findMaster(BlockGetter level, BlockPos pos, Direction facing) {
        BlockState here = level.getBlockState(pos);
        if (here.getBlock() instanceof WellBlock && here.getValue(HorizontalDirectionalBlock.FACING) == facing) {
            return pos;
        }
        for (int y = 0; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (x == 0 && y == 0 && z == 0) {
                        continue;
                    }
                    BlockPos master = pos.offset(-x, -y, -z);
                    BlockState state = level.getBlockState(master);
                    if (state.getBlock() instanceof WellBlock && state.getValue(HorizontalDirectionalBlock.FACING) == facing) {
                        return master;
                    }
                }
            }
        }
        return null;
    }

    private static boolean outside(BlockGetter level, BlockPos pos) {
        return pos.getY() < level.getMinBuildHeight() || pos.getY() >= level.getMaxBuildHeight();
    }

    public record Column(int x, int z) {}
}
