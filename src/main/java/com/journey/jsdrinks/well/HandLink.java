package com.journey.jsdrinks.well;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;

public record HandLink(ResourceKey<Level> dimension, BlockPos pos, ItemStack stack) {
    public static final IAttachmentSerializer<CompoundTag, HandLink> SERIALIZER = new IAttachmentSerializer<>() {
        @Override
        public HandLink read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider registries) {
            ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("dimension")));
            BlockPos pos = BlockPos.of(tag.getLong("pos"));
            ItemStack stack = ItemStack.parseOptional(registries, tag.getCompound("stack"));
            return new HandLink(dimension, pos, stack);
        }

        @Override
        public CompoundTag write(HandLink value, HolderLookup.Provider registries) {
            CompoundTag tag = new CompoundTag();
            tag.putString("dimension", value.dimension.location().toString());
            tag.putLong("pos", value.pos.asLong());
            tag.put("stack", value.stack.save(registries));
            return tag;
        }
    };
}
