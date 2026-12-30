package com.journey.jsdrinks.well;

import com.journey.jsdrinks.JourneyDrinks;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

public final class WellTags {
    public static final TagKey<Block> WELL_LINING = TagKey.create(Registries.BLOCK, id("well_lining"));
    public static final TagKey<Fluid> WELL_FLUIDS = TagKey.create(Registries.FLUID, id("well_fluids"));
    public static final TagKey<Item> BARRELS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("tfc", "barrels"));

    private WellTags() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(JourneyDrinks.MODID, path);
    }
}
