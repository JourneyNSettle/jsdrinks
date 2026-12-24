package com.journey.jsdrinks.mixin.client;

import net.dries007.tfc.client.screen.BlockEntityScreen;
import net.dries007.tfc.common.blockentities.InventoryBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * {@code blockEntity} lives on {@link BlockEntityScreen}, not on the pot or barrel screen.
 * A shadow on the subclass cannot see it.
 */
@Mixin(BlockEntityScreen.class)
public interface BlockEntityScreenAccess {
    @Accessor("blockEntity")
    InventoryBlockEntity<?> jsdrinks$getBlockEntity();
}
