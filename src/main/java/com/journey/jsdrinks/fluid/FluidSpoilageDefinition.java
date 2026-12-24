package com.journey.jsdrinks.fluid;

import java.util.Collection;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.dries007.tfc.util.data.DataManager;
import net.dries007.tfc.util.data.DataManagers;

import com.journey.jsdrinks.JourneyDrinks;

/**
 * Datapack entry {@code data/<namespace>/jsdrinks/fluid_spoilage/<name>.json}.
 * Loaded through TFC's data-manager registry so the definitions sync to the client.
 */
public record FluidSpoilageDefinition(FluidIngredient ingredient, long ticks) {
    public static final Codec<FluidSpoilageDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        FluidIngredient.CODEC_NON_EMPTY.fieldOf("ingredient").forGetter(FluidSpoilageDefinition::ingredient),
        Codec.LONG.fieldOf("ticks").forGetter(FluidSpoilageDefinition::ticks)
    ).apply(instance, FluidSpoilageDefinition::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidSpoilageDefinition> STREAM_CODEC = StreamCodec.composite(
        FluidIngredient.STREAM_CODEC, FluidSpoilageDefinition::ingredient,
        ByteBufCodecs.VAR_LONG, FluidSpoilageDefinition::ticks,
        FluidSpoilageDefinition::new
    );

    public static final DataManager<FluidSpoilageDefinition> MANAGER = new DataManager<>(
        ResourceLocation.fromNamespaceAndPath(JourneyDrinks.MODID, "fluid_spoilage"),
        CODEC,
        STREAM_CODEC
    );

    public static final DeferredRegister<DataManager<?>> MANAGERS = DeferredRegister.create(DataManagers.KEY, JourneyDrinks.MODID);

    static {
        MANAGERS.register(MANAGER.getName(), () -> MANAGER);
    }

    /**
     * Lifetime of {@code fluid}, preferring the definition whose ingredient lists fewer fluids.
     * A single fluid therefore wins over a tag that also contains it.
     */
    public static long lifetime(Fluid fluid) {
        final FluidStack probe = new FluidStack(fluid, 1);
        FluidSpoilageDefinition best = null;
        int bestSize = Integer.MAX_VALUE;
        final Collection<FluidSpoilageDefinition> values = MANAGER.getValues();
        for (FluidSpoilageDefinition definition : values) {
            if (!definition.ingredient.test(probe)) {
                continue;
            }
            final int size = definition.ingredient.getStacks().length;
            if (size > 0 && size < bestSize) {
                best = definition;
                bestSize = size;
            }
        }
        return best == null ? -1L : best.ticks;
    }
}
