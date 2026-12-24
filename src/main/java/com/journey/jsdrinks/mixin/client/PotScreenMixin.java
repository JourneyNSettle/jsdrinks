package com.journey.jsdrinks.mixin.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import com.journey.jsdrinks.fluid.FluidSpoilageLogic;
import net.dries007.tfc.client.screen.PotScreen;
import net.dries007.tfc.common.blockentities.InventoryBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(PotScreen.class)
public abstract class PotScreenMixin {
    /** Erased type of {@code BlockEntityScreen.blockEntity}. A more specific type does not match the field. */
    @Shadow
    protected InventoryBlockEntity<?> blockEntity;

    @Redirect(
        method = "renderTooltip",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;renderTooltip(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;II)V",
            ordinal = 0
        )
    )
    private void jsdrinks$fluidTooltip(GuiGraphics graphics, Font font, Component text, int mouseX, int mouseY) {
        final List<Component> lines = new ArrayList<>();
        lines.add(text);
        lines.addAll(FluidSpoilageLogic.tooltipLines(((IFluidHandler) this.blockEntity.getInventory()).getFluidInTank(0)));
        graphics.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
    }
}
