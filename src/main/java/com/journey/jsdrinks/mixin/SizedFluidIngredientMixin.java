package com.journey.jsdrinks.mixin;

import com.journey.jsdrinks.fluid.FluidSpoilageLogic;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Barrel, pot, FirmaLife vat and mixing-bowl recipes all test fluid inputs through this class.
 * A rotten portion matches none of them. Drinkable lookup uses {@code FluidIngredient} directly, so drinking still resolves.
 */
@Mixin(SizedFluidIngredient.class)
public abstract class SizedFluidIngredientMixin {
    @Inject(method = "test(Lnet/neoforged/neoforge/fluids/FluidStack;)Z", at = @At("HEAD"), cancellable = true)
    private void jsdrinks$rejectRotten(FluidStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (FluidSpoilageLogic.isRotten(stack)) {
            cir.setReturnValue(false);
        }
    }
}
