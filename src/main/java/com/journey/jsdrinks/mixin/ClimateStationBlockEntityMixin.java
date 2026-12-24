package com.journey.jsdrinks.mixin;

import com.eerussianguy.firmalife.common.blockentities.ClimateStationBlockEntity;
import com.journey.jsdrinks.fluid.CellarTracker;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClimateStationBlockEntity.class)
public abstract class ClimateStationBlockEntityMixin {
    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void jsdrinks$loadCellar(CompoundTag tag, HolderLookup.Provider provider, CallbackInfo ci) {
        final ClimateStationBlockEntity station = (ClimateStationBlockEntity) (Object) this;
        final Level level = station.getLevel();
        if (level != null) {
            CellarTracker.sync(level, station.getBlockPos());
        }
    }
}
