package com.journey.jsdrinks.mixin;

import com.journey.jsdrinks.fluid.CellarTracker;
import net.dries007.tfc.common.blockentities.BarrelBlockEntity;
import net.dries007.tfc.common.blocks.devices.BarrelBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A sealed barrel slows whatever spoilable fluid is inside. A cold FirmaLife cellar slows it further.
 * Checked from the tick so a recipe that replaces the fluid while the barrel stays sealed is covered too.
 */
@Mixin(BarrelBlockEntity.class)
public abstract class BarrelBlockEntityMixin {
    @Inject(method = "serverTick", at = @At("TAIL"))
    private static void jsdrinks$preserveWhileSealed(Level level, BlockPos pos, BlockState state, BarrelBlockEntity barrel, CallbackInfo ci) {
        if (level.isClientSide) {
            return;
        }
        final FluidStack fluid = barrel.getInventory().getFluidInTank(0);
        if (CellarTracker.refresh(level, pos, fluid, state.getValue(BarrelBlock.SEALED))) {
            barrel.markForSync();
        }
    }
}
