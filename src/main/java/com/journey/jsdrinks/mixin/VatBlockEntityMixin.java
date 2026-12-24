package com.journey.jsdrinks.mixin;

import com.eerussianguy.firmalife.common.blockentities.VatBlockEntity;
import com.journey.jsdrinks.fluid.CellarPreservation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VatBlockEntity.class)
public abstract class VatBlockEntityMixin {
    @Inject(method = "serverTick", at = @At("TAIL"))
    private static void jsdrinks$cellar(Level level, BlockPos pos, BlockState state, VatBlockEntity vat, CallbackInfo ci) {
        CellarPreservation.refreshOpenTank(level, pos, (IFluidHandler) vat.getInventory(), vat);
    }
}
