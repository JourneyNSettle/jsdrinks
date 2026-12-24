package com.journey.jsdrinks.mixin;

import com.journey.jsdrinks.fluid.FluidSpoilageLogic;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stamps a creation date on perishable fluids. Two portions of the same fluid keep the earlier expiry.
 * NeoForge otherwise refuses the fill, because the dates are different components.
 */
@Mixin(FluidTank.class)
public abstract class FluidTankMixin {
    @Shadow
    protected FluidStack fluid;

    @Shadow
    protected int capacity;

    @Shadow
    public abstract boolean isFluidValid(FluidStack stack);

    @Shadow
    protected void onContentsChanged() {}

    @Inject(method = "fill", at = @At("HEAD"), cancellable = true)
    private void jsdrinks$fillPerishable(FluidStack resource, IFluidHandler.FluidAction action, CallbackInfoReturnable<Integer> cir) {
        if (resource.isEmpty() || !isFluidValid(resource)) {
            return;
        }
        final boolean incoming = FluidSpoilageLogic.isPerishable(resource);
        final boolean stored = FluidSpoilageLogic.isPerishable(this.fluid);
        if (!incoming && !stored) {
            return;
        }
        if (!this.fluid.isEmpty() && !FluidSpoilageLogic.canMerge(this.fluid, resource)) {
            return;
        }
        if (action.simulate()) {
            final int room = this.fluid.isEmpty() ? this.capacity : this.capacity - this.fluid.getAmount();
            cir.setReturnValue(Math.min(room, resource.getAmount()));
            return;
        }
        if (this.fluid.isEmpty()) {
            this.fluid = FluidSpoilageLogic.stampedCopy(resource, Math.min(this.capacity, resource.getAmount()));
            onContentsChanged();
            cir.setReturnValue(this.fluid.getAmount());
            return;
        }
        final int room = this.capacity - this.fluid.getAmount();
        final int filled = Math.min(room, resource.getAmount());
        if (filled <= 0) {
            cir.setReturnValue(0);
            return;
        }
        FluidSpoilageLogic.takeEarlierExpiry(this.fluid, resource);
        if (resource.getAmount() < room) {
            this.fluid.grow(resource.getAmount());
        } else {
            this.fluid.setAmount(this.capacity);
        }
        onContentsChanged();
        cir.setReturnValue(filled);
    }

    @Inject(
        method = "drain(ILnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)Lnet/neoforged/neoforge/fluids/FluidStack;",
        at = @At("RETURN")
    )
    private void jsdrinks$dropBonusOnDrain(int maxDrain, IFluidHandler.FluidAction action, CallbackInfoReturnable<FluidStack> cir) {
        final FluidStack drained = cir.getReturnValue();
        if (drained != null && !drained.isEmpty()) {
            FluidSpoilageLogic.setModifier(drained, 1.0f);
        }
    }
}
