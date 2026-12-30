package com.journey.jsdrinks.client.well;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class WellHandleModel {
    private static final Set<Direction> FACES = EnumSet.allOf(Direction.class);
    private final ModelPart axle;

    public WellHandleModel() {
        axle = new ModelPart(List.of(
            cube(0, 0, -1.0F, -1.0F, -14.0F, 2.0F, 2.0F, 28.0F)
        ), Map.of());
        axle.setPos(0.0F, 0.0F, 0.0F);
    }

    public void render(com.mojang.blaze3d.vertex.PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer consumer, int light, int overlay, float spin) {
        axle.zRot = spin;
        axle.render(pose, consumer, light, overlay);
    }

    private static ModelPart.Cube cube(int u, int v, float x, float y, float z, float width, float height, float depth) {
        return new ModelPart.Cube(u, v, x, y, z, width, height, depth, 0.0F, 0.0F, 0.0F, false, 32.0F, 32.0F, FACES);
    }
}
