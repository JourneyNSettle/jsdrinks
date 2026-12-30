package com.journey.jsdrinks.compat;

import com.journey.jsdrinks.fluid.FluidSpoilageLogic;
import com.journey.jsdrinks.registry.JSDFluids;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * White tea cools and red tea warms, but only while Cold Sweat is installed.
 */
public final class TeaColdSweat {
    private static final int DURATION = 3600;
    private static Boolean loaded;

    private TeaColdSweat() {
    }

    public static boolean isLoaded() {
        if (loaded == null) {
            loaded = ModList.get().isLoaded("cold_sweat") || ModList.get().isLoaded("coldsweat");
        }
        return loaded;
    }

    public static void onDrink(Player player, FluidStack fluid) {
        if (player.level().isClientSide || fluid.isEmpty() || !isLoaded() || FluidSpoilageLogic.isRotten(fluid)) {
            return;
        }
        Fluid type = fluid.getFluid();
        if (type == JSDFluids.WHITE_TEA.getSource()) {
            apply(player, "frigidness");
        } else if (type == JSDFluids.RED_TEA.getSource()) {
            apply(player, "warmth");
        }
    }

    private static void apply(Player player, String path) {
        ResourceLocation effectId = ResourceLocation.fromNamespaceAndPath("cold_sweat", path);
        var effect = BuiltInRegistries.MOB_EFFECT.getHolder(effectId);
        if (effect.isPresent()) {
            Holder<MobEffect> holder = effect.get();
            player.addEffect(new MobEffectInstance(holder, DURATION, 0, false, true, true));
        }
    }
}
