package com.journey.jsdrinks.mixin;

import com.journey.jsdrinks.fluid.FluidSpoilageLogic;
import net.dries007.tfc.common.component.fluid.FluidComponent;
import net.dries007.tfc.common.component.fluid.FluidContainerInfo;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Same date rules as {@link FluidTankMixin}, for jugs, bottles, wine glasses and other TFC fluid items.
 */
@Mixin(FluidComponent.class)
public abstract class FluidComponentMixin {
    @Inject(method = "fill", at = @At("HEAD"), cancellable = true)
    private static void jsdrinks$fillPerishable(FluidStack content, FluidStack input, FluidContainerInfo info, CallbackInfoReturnable<FluidComponent.FillInfo> cir) {
        final FluidComponent.FillInfo result = FluidSpoilageLogic.fillContainer(content, input, info);
        if (result != null) {
            cir.setReturnValue(result);
        }
    }

    @Inject(method = "drain", at = @At("RETURN"))
    private static void jsdrinks$dropBonusOnDrain(FluidStack content, int amount, CallbackInfoReturnable<FluidComponent.DrainInfo> cir) {
        final FluidComponent.DrainInfo drained = cir.getReturnValue();
        if (drained != null && !drained.drained().isEmpty()) {
            FluidSpoilageLogic.setModifier(drained.drained(), 1.0f);
        }
    }
}
