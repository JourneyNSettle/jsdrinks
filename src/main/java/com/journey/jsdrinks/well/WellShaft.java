package com.journey.jsdrinks.well;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import com.journey.jsdrinks.well.WellTags;
import com.journey.jsdrinks.block.well.WellGeometry;

public final class WellShaft {
    private WellShaft() {}

    public record Result(int depth, Fluid fluid) {
        public static final Result INVALID = new Result(0, Fluids.EMPTY);

        public boolean valid() {
            return depth > 0 && fluid != null && fluid != Fluids.EMPTY;
        }
    }

    public static Result scan(Level level, BlockPos master, Direction facing, int minDepth) {
        int startY = master.getY() - 1;
        var columns = WellGeometry.columns(master, facing);
        for (int y = startY; y >= level.getMinBuildHeight(); y--) {
            for (BlockPos wall : WellGeometry.walls(master, facing, y)) {
                if (!level.getBlockState(wall).is(WellTags.WELL_LINING)) {
                    return Result.INVALID;
                }
            }
            int depth = startY - y;
            if (depth < minDepth) {
                continue;
            }
            for (WellGeometry.Column column : columns) {
                FluidState fluid = level.getFluidState(new BlockPos(column.x(), y, column.z()));
                if (fluid.isSource() && fluid.is(WellTags.WELL_FLUIDS)) {
                    return new Result(depth, fluid.getType());
                }
            }
        }
        return Result.INVALID;
    }
}
