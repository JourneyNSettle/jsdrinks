package com.journey.jsdrinks.well;

import com.journey.jsdrinks.JourneyDrinks;

import com.mojang.serialization.Codec;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import com.journey.jsdrinks.well.HandLink;

import java.util.function.Supplier;

public final class WellAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, JourneyDrinks.MODID);

    public static final Supplier<AttachmentType<HandLink>> HAND_LINK = ATTACHMENTS.register("hand_link", () -> AttachmentType.builder(() -> new HandLink(
        net.minecraft.world.level.Level.OVERWORLD,
        net.minecraft.core.BlockPos.ZERO,
        net.minecraft.world.item.ItemStack.EMPTY
    )).serialize(HandLink.SERIALIZER).build());

    public static final Supplier<AttachmentType<Boolean>> ROPED = ATTACHMENTS.register(
        "roped",
        () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).build()
    );

    private WellAttachments() {}
}
