package com.journey.jsdrinks.mixin;

import com.journey.jsdrinks.fluid.CellarPreservation;
import net.dries007.tfc.common.blockentities.AbstractFirepitBlockEntity;
import net.dries007.tfc.common.blockentities.PotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractFirepitBlockEntity.class)
public abstract class PotBlockEntityMixin {
    @Inject(method = "serverTick", at = @At("TAIL"))
    private static void jsdrinks$cellar(Level level, BlockPos pos, BlockState state, AbstractFirepitBlockEntity<?> firepit, CallbackInfo ci) {
        if (firepit instanceof PotBlockEntity pot) {
            CellarPreservation.refreshOpenTank(level, pos, (IFluidHandler) pot.getInventory(), pot);
        }
    }
}
