package com.journey.jsdrinks.mixin;

import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.journey.jsdrinks.well.WellAttachments;

@Mixin(HopperBlockEntity.class)
public class HopperBlockEntityMixin {
    @Inject(method = "addItem(Lnet/minecraft/world/Container;Lnet/minecraft/world/entity/item/ItemEntity;)Z", at = @At("HEAD"), cancellable = true)
    private static void jsdrinks$skipRoped(Container container, ItemEntity item, CallbackInfoReturnable<Boolean> callback) {
        if (item.getExistingData(WellAttachments.ROPED).orElse(false)) {
            callback.setReturnValue(false);
        }
    }
}
