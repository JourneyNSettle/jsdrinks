package com.journey.jsdrinks.registry;

import com.journey.jsdrinks.JourneyDrinks;
import com.journey.jsdrinks.block.entity.WellBlockEntity;
import com.journey.jsdrinks.block.well.WellBlock;
import com.journey.jsdrinks.block.well.WellBlockItem;
import com.journey.jsdrinks.block.well.WellPartBlock;
import com.journey.jsdrinks.well.WellAttachments;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class JSDWells {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(JourneyDrinks.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(JourneyDrinks.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, JourneyDrinks.MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, JourneyDrinks.MODID);

    public static final DeferredBlock<WellBlock> WELL = BLOCKS.register("well", () -> new WellBlock(properties()));
    public static final DeferredBlock<WellPartBlock> WELL_PART = BLOCKS.register("well_part", () -> new WellPartBlock(properties()));
    public static final DeferredItem<WellBlockItem> WELL_ITEM = ITEMS.register("well", () -> new WellBlockItem(WELL.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WellBlockEntity>> WELL_BE = BLOCK_ENTITIES.register(
        "well",
        () -> BlockEntityType.Builder.of(WellBlockEntity::new, WELL.get()).build(null)
    );
    public static final DeferredHolder<SoundEvent, SoundEvent> WELL_USE = SOUNDS.register(
        "well_use",
        () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(JourneyDrinks.MODID, "well_use"))
    );
    public static final DeferredHolder<SoundEvent, SoundEvent> WELL_CONNECT = SOUNDS.register(
        "well_connect",
        () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(JourneyDrinks.MODID, "well_connect"))
    );

    private JSDWells() {}

    public static void register(net.neoforged.bus.api.IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        SOUNDS.register(modBus);
        WellAttachments.ATTACHMENTS.register(modBus);
    }

    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(35.0F, 140.0F)
            .sound(SoundType.STONE)
            .noOcclusion();
    }
}
