package com.journey.jsdrinks.fluid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Creation time of one portion of a perishable fluid, measured in TFC player ticks.
 * {@code modifier} scales decay speed. Values below 1 make the remaining life longer.
 */
public record FluidSpoilage(long creationDate, float modifier) {
    /** Already rotten. The date is no longer meaningful. */
    public static final long ROTTEN = -2L;

    public static final Codec<FluidSpoilage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.LONG.fieldOf("creation_date").forGetter(FluidSpoilage::creationDate),
        Codec.FLOAT.optionalFieldOf("modifier", 1.0f).forGetter(FluidSpoilage::modifier)
    ).apply(instance, FluidSpoilage::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidSpoilage> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_LONG, FluidSpoilage::creationDate,
        ByteBufCodecs.FLOAT, FluidSpoilage::modifier,
        FluidSpoilage::new
    );

    public FluidSpoilage {
        if (modifier <= 0.0f) {
            modifier = 1.0f;
        }
    }
}
