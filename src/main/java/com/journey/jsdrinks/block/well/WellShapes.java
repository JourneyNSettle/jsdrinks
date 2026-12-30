package com.journey.jsdrinks.block.well;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class WellShapes {
    private static final VoxelShape[] SHAPES = new VoxelShape[18];

    static {
        SHAPES[0] = Shapes.or(Shapes.or(Block.box(0.9, 3, 4.5, 3.9, 16, 9.0), Block.box(0.0, 0, 0.0, 6.0, 4, 16)), Block.box(6.0, 0, 0.0, 16, 4, 6.0));
        SHAPES[1] = Shapes.or(Block.box(0, 0, 0.0, 2.0, 4, 6.0), Block.box(2.0, 0, 0.0, 16, 4, 6.0));
        SHAPES[2] = Shapes.or(Shapes.or(Block.box(9.1, 3, 4.5, 12.1, 16, 9.0), Block.box(10.0, 0, 0.0, 16.0, 4, 16)), Block.box(0, 0, 0.0, 10.0, 4, 6.0));
        SHAPES[3] = Shapes.or(Block.box(0.0, 0, 8.0, 6.0, 4, 16), Block.box(0.0, 0, 0, 6.0, 4, 8.0));
        SHAPES[4] = Shapes.empty();
        SHAPES[5] = Shapes.or(Block.box(10.0, 0, 0, 16.0, 4, 8.0), Block.box(10.0, 0, 8.0, 16.0, 4, 16));
        SHAPES[6] = Shapes.or(Shapes.or(Block.box(0.9, 3, 7.0, 3.9, 16, 11.5), Block.box(0.0, 0, 0, 6.0, 4, 16.0)), Block.box(6.0, 0, 10.0, 16, 4, 16.0));
        SHAPES[7] = Shapes.or(Block.box(2.0, 0, 10.0, 16, 4, 16.0), Block.box(0, 0, 10.0, 2.0, 4, 16.0));
        SHAPES[8] = Shapes.or(Shapes.or(Block.box(9.1, 3, 7.0, 12.1, 16, 11.5), Block.box(10.0, 0, 0, 16.0, 4, 16.0)), Block.box(0, 0, 10.0, 10.0, 4, 16.0));
        SHAPES[9] = Shapes.or(Shapes.or(Block.box(15.0, 5.5, 5.55, 16, 8.5, 8.55), Block.box(0.9, 0, 4.5, 3.9, 15, 9.0)), Block.box(6.0, 13, 0.0, 16, 15, 16));
        SHAPES[10] = Shapes.or(Shapes.or(Block.box(0, 5.5, 5.55, 16, 8.5, 8.55), Block.box(0, 13, 0.0, 8.0, 15, 16)), Block.box(8.0, 13, 0.0, 16, 15, 16));
        SHAPES[11] = Shapes.or(Shapes.or(Block.box(0, 5.5, 5.55, 1.0, 8.5, 8.55), Block.box(9.1, 0, 4.5, 12.1, 15, 9.0)), Block.box(0, 13, 0.0, 10.0, 15, 16));
        SHAPES[12] = Shapes.or(Block.box(6.0, 13, 0, 16, 15, 8.0), Block.box(6.0, 13, 8.0, 16, 15, 16));
        SHAPES[13] = Shapes.or(Shapes.or(Shapes.or(Shapes.or(Block.box(0, 13, 0, 8.0, 15, 8.0), Block.box(0, 13, 8.0, 8.0, 15, 16)), Block.box(8.0, 13, 0, 16, 15, 8.0)), Block.box(8.0, 13, 8.0, 16, 15, 16)), Block.box(4, 4, 4, 12, 12, 12));
        SHAPES[14] = Shapes.or(Block.box(0, 13, 0, 10.0, 15, 8.0), Block.box(0, 13, 8.0, 10.0, 15, 16));
        SHAPES[15] = Shapes.or(Shapes.or(Block.box(15.0, 5.5, 7.45, 16, 8.5, 10.45), Block.box(0.9, 0, 7.0, 3.9, 15, 11.5)), Block.box(6.0, 13, 0, 16, 15, 16.0));
        SHAPES[16] = Shapes.or(Shapes.or(Block.box(0, 5.5, 7.45, 16, 8.5, 10.45), Block.box(0, 13, 0, 8.0, 15, 16.0)), Block.box(8.0, 13, 0, 16, 15, 16.0));
        SHAPES[17] = Shapes.or(Shapes.or(Block.box(0, 5.5, 7.45, 1.0, 8.5, 10.45), Block.box(9.1, 0, 7.0, 12.1, 15, 11.5)), Block.box(0, 13, 0, 10.0, 15, 16.0));
    }

    private WellShapes() {}

    public static VoxelShape at(BlockPos master, BlockPos pos) {
        int dx = pos.getX() - master.getX() + 1;
        int dz = pos.getZ() - master.getZ() + 1;
        int dy = pos.getY() - master.getY();
        if (dx < 0 || dx > 2 || dz < 0 || dz > 2 || dy < 0 || dy > 1) {
            return Shapes.empty();
        }
        return SHAPES[dx + dz * 3 + dy * 9];
    }
}
