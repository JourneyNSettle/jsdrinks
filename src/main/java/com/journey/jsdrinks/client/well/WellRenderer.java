package com.journey.jsdrinks.client.well;

import com.journey.jsdrinks.JourneyDrinks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import com.journey.jsdrinks.registry.JSDWells;
import com.journey.jsdrinks.block.well.WellBlock;
import com.journey.jsdrinks.block.entity.WellBlockEntity;

import java.util.UUID;

public class WellRenderer implements BlockEntityRenderer<WellBlockEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(JourneyDrinks.MODID, "textures/block/well_handle.png");
    private final WellHandleModel handle;

    public WellRenderer(BlockEntityRendererProvider.Context context) {
        this.handle = new WellHandleModel();
    }

    @Override
    public void render(WellBlockEntity well, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Entity target = ropeTarget(well);
        if (target != null) {
            renderRope(well, target, partialTick, pose, buffers);
        }
        Direction facing = well.getBlockState().getValue(WellBlock.FACING);
        float spin = well.crankAngle();
        pose.pushPose();
        pose.translate(0.5, 1.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(yaw(facing)));
        pose.mulPose(Axis.XP.rotation(spin));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        handle.render(pose, consumer, light, overlay, 0.0F);
        pose.popPose();
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(WellBlockEntity well) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 64;
    }

    private static Entity ropeTarget(WellBlockEntity well) {
        Level level = well.getLevel();
        if (level == null) {
            return null;
        }
        UUID playerId = well.linkedPlayerId();
        if (playerId != null && level instanceof ClientLevel client) {
            for (var player : client.players()) {
                if (player.getUUID().equals(playerId)) {
                    return player;
                }
            }
        }
        int id = well.ropeEntityId();
        return id >= 0 ? level.getEntity(id) : null;
    }

    private static void renderRope(WellBlockEntity well, Entity entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        Direction facing = well.getBlockState().getValue(WellBlock.FACING);
        double x = 0.5;
        double y = 1.5;
        double z = 0.5;
        double yaw = lerp(entity.yRotO, entity.getYRot(), partialTick * 0.5F) * (Math.PI / 180.0);
        double pitch = lerp(entity.xRotO, entity.getXRot(), partialTick * 0.5F) * (Math.PI / 180.0);
        double side = Math.cos(yaw);
        double forward = Math.sin(yaw);
        double pitchSin = Math.sin(pitch);
        if (entity instanceof ItemEntity) {
            switch (facing) {
                case WEST -> {
                    side = 0.0;
                    forward = 0.0;
                    pitchSin = -1.0;
                }
                case NORTH -> {
                    side = 1.0;
                    forward = 1.0;
                    pitchSin = -1.0;
                }
                case EAST -> {
                    side = 0.0;
                    forward = 1.0;
                    pitchSin = -1.0;
                }
                case SOUTH -> {
                    side = -1.0;
                    forward = 1.0;
                    pitchSin = -1.0;
                }
                default -> {
                }
            }
        }
        double pitchCos = Math.cos(pitch);
        double entityX = lerp(entity.xOld, entity.getX(), partialTick);
        double entityY = lerp(entity.yOld, entity.getY(), partialTick);
        double entityZ = lerp(entity.zOld, entity.getZ(), partialTick);
        float eye = entity.getEyeHeight();
        double endX = entityX - side * 0.7 - forward * 0.5 * pitchCos;
        double endY = entityY + eye * 0.7 - pitchSin * 0.5 - 0.25;
        double endZ = entityZ - forward * 0.7 + side * 0.5 * pitchCos;
        x += Math.cos(20.0) * 0.4;
        z += Math.sin(20.0) * 0.4;
        BlockPos origin = well.getBlockPos();
        double dx = endX - origin.getX();
        double dy = endY - origin.getY();
        double dz = endZ - origin.getZ();
        VertexConsumer consumer = buffers.getBuffer(RenderType.lines());
        Vec3 previous = new Vec3(x, y + (24.0 / 18.0) + 0.125, z);
        for (int step = 1; step <= 24; step++) {
            float fraction = step / 24.0F;
            double px = x + dx * fraction;
            double py = y + dy * (fraction * fraction + fraction) * 0.5 + (24.0F - step) / 18.0F + 0.125;
            double pz = z + dz * fraction;
            Vec3 next = new Vec3(px, py, pz);
            float shade = step % 2 == 0 ? 0.7F : 1.0F;
            line(consumer, pose, previous, next, 0.5F * shade, 0.4F * shade, 0.3F * shade);
            line(consumer, pose, previous.add(0.02, 0.02, 0.0), next.add(0.02, 0.02, 0.0), 0.5F * shade, 0.4F * shade, 0.3F * shade);
            previous = next;
        }
    }

    private static void line(VertexConsumer consumer, PoseStack pose, Vec3 from, Vec3 to, float red, float green, float blue) {
        float nx = (float) (to.x - from.x);
        float ny = (float) (to.y - from.y);
        float nz = (float) (to.z - from.z);
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length > 1.0E-4F) {
            nx /= length;
            ny /= length;
            nz /= length;
        } else {
            ny = 1.0F;
        }
        consumer.addVertex(pose.last(), (float) from.x, (float) from.y, (float) from.z).setColor(red, green, blue, 1.0F).setNormal(pose.last(), nx, ny, nz);
        consumer.addVertex(pose.last(), (float) to.x, (float) to.y, (float) to.z).setColor(red, green, blue, 1.0F).setNormal(pose.last(), nx, ny, nz);
    }

    private static float yaw(Direction facing) {
        return switch (facing) {
            case SOUTH -> -90.0F;
            case WEST -> 180.0F;
            case NORTH -> 90.0F;
            default -> 0.0F;
        };
    }

    private static double lerp(double from, double to, double fraction) {
        return from + (to - from) * fraction;
    }
}
