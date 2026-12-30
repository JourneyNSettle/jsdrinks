package com.journey.jsdrinks.client.well;

import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import com.journey.jsdrinks.registry.JSDWells;

public final class WellClient {
    private WellClient() {}

    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(JSDWells.WELL_BE.get(), WellRenderer::new);
    }
}
