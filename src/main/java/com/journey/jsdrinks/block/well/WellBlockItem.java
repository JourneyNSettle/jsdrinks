package com.journey.jsdrinks.block.well;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import com.journey.jsdrinks.JSDConfig;

import java.util.List;

public class WellBlockItem extends BlockItem {
    public WellBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.jsdrinks.well.tooltip", JSDConfig.MIN_DEPTH.get()).withStyle(ChatFormatting.DARK_PURPLE));
    }
}
