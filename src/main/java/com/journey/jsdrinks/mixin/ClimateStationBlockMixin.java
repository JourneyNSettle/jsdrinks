package com.journey.jsdrinks.mixin;

import com.eerussianguy.firmalife.common.blocks.greenhouse.ClimateStationBlock;
import com.journey.jsdrinks.fluid.CellarTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClimateStationBlock.class)
public abstract class ClimateStationBlockMixin {
    @Inject(method = "check", at = @At("RETURN"))
    private static void jsdrinks$syncCellar(Level level, BlockPos pos, BlockState state, CallbackInfoReturnable<?> cir) {
        CellarTracker.sync(level, pos);
    }

    @Inject(method = "denyAll", at = @At("TAIL"))
    private static void jsdrinks$clearCellar(Level level, BlockPos pos, CallbackInfo ci) {
        CellarTracker.clear(level, pos);
    }
}
