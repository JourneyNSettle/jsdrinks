package com.journey.jsdrinks.event;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import com.journey.jsdrinks.JSDConfig;
import com.journey.jsdrinks.well.WellAttachments;
import com.journey.jsdrinks.block.entity.WellBlockEntity;
import com.journey.jsdrinks.well.HandLink;

public final class WellEvents {
    private WellEvents() {}

    public static void onToss(ItemTossEvent event) {
        Player player = event.getPlayer();
        if (player.level().isClientSide) {
            return;
        }
        HandLink link = player.getExistingData(WellAttachments.HAND_LINK).orElse(null);
        if (link == null || link.stack().isEmpty()) {
            return;
        }
        ItemEntity tossed = event.getEntity();
        ItemStack stack = tossed.getItem();
        if (stack.getCount() != link.stack().getCount() || !ItemStack.isSameItemSameComponents(stack, link.stack())) {
            return;
        }
        if (!player.level().dimension().equals(link.dimension())) {
            player.removeData(WellAttachments.HAND_LINK);
            return;
        }
        if (player.level().getBlockEntity(link.pos()) instanceof WellBlockEntity well) {
            well.catchTossed(tossed);
            player.removeData(WellAttachments.HAND_LINK);
        } else {
            player.removeData(WellAttachments.HAND_LINK);
        }
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || !(player instanceof ServerPlayer)) {
            return;
        }
        HandLink link = player.getExistingData(WellAttachments.HAND_LINK).orElse(null);
        if (link == null || link.stack().isEmpty()) {
            return;
        }
        boolean wrongDimension = !player.level().dimension().equals(link.dimension());
        boolean tooFar = player.distanceToSqr(link.pos().getX(), link.pos().getY(), link.pos().getZ()) > JSDConfig.unlinkDistanceSqr();
        if (!wrongDimension && !tooFar) {
            return;
        }
        player.removeData(WellAttachments.HAND_LINK);
        ServerLevel target = player.getServer().getLevel(link.dimension());
        if (target != null && target.getBlockEntity(link.pos()) instanceof WellBlockEntity well) {
            well.unlinkPlayer(player.getUUID());
        }
    }
}
