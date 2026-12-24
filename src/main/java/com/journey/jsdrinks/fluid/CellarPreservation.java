package com.journey.jsdrinks.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import net.dries007.tfc.common.blockentities.TFCBlockEntity;

/** Applies the cellar bonus to a block that stores fluid but is not a barrel. */
public final class CellarPreservation {
    private CellarPreservation() {}

    public static void refreshOpenTank(Level level, BlockPos pos, IFluidHandler tank, TFCBlockEntity holder) {
        if (level.isClientSide || tank == null) {
            return;
        }
        final FluidStack fluid = tank.getFluidInTank(0);
        if (CellarTracker.refresh(level, pos, fluid, false)) {
            holder.markForSync();
        }
    }
}
