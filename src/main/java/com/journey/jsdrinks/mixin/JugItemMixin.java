package com.journey.jsdrinks.mixin;

import com.journey.jsdrinks.fluid.FluidSpoilageLogic;
import net.dries007.tfc.common.items.JugItem;
import net.dries007.tfc.util.data.Drinkable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Covers the ceramic jug and FirmaLife's wine glass, which extends it.
 */
@Mixin(JugItem.class)
public abstract class JugItemMixin {
    private static final ThreadLocal<FluidStack> DRINKING = new ThreadLocal<>();

    @Inject(method = "finishUsingItem", at = @At("HEAD"))
    private void jsdrinks$rememberRot(ItemStack stack, Level level, LivingEntity entity, CallbackInfoReturnable<ItemStack> cir) {
        final IFluidHandler handler = stack.getCapability(Capabilities.FluidHandler.ITEM);
        DRINKING.set(handler == null ? FluidStack.EMPTY : handler.getFluidInTank(0).copy());
    }

    @Redirect(
        method = "finishUsingItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/dries007/tfc/util/data/Drinkable;onDrink(Lnet/minecraft/world/entity/player/Player;I)V"
        )
    )
    private void jsdrinks$drinkOrPoison(Drinkable drinkable, Player player, int amount) {
        final FluidStack fluid = DRINKING.get();
        if (fluid != null && FluidSpoilageLogic.isRotten(fluid)) {
            FluidSpoilageLogic.poison(player);
            return;
        }
        drinkable.onDrink(player, amount);
    }

    @Inject(method = "finishUsingItem", at = @At("RETURN"))
    private void jsdrinks$clearRot(ItemStack stack, Level level, LivingEntity entity, CallbackInfoReturnable<ItemStack> cir) {
        final FluidStack fluid = DRINKING.get();
        DRINKING.remove();
        if (fluid != null && entity instanceof Player player) {
            com.journey.jsdrinks.compat.TeaColdSweat.onDrink(player, fluid);
        }
    }
}
