package com.journey.jsdrinks.mixin;

import java.util.Set;
import com.eerussianguy.firmalife.common.blockentities.ClimateStationBlockEntity;
import com.eerussianguy.firmalife.common.blockentities.ClimateType;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClimateStationBlockEntity.class)
public interface ClimateStationAccess {
    @Accessor("positions")
    Set<BlockPos> jsdrinks$getPositions();

    @Accessor("type")
    ClimateType jsdrinks$getType();
}
