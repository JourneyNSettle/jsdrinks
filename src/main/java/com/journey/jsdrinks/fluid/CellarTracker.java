package com.journey.jsdrinks.fluid;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import com.eerussianguy.firmalife.common.blockentities.ClimateStationBlockEntity;
import com.journey.jsdrinks.mixin.ClimateStationAccess;
import com.eerussianguy.firmalife.common.blockentities.ClimateType;
import com.eerussianguy.firmalife.common.blocks.greenhouse.ClimateStationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import net.dries007.tfc.util.climate.Climate;

import com.journey.jsdrinks.JSDConfig;

/**
 * Remembers the interior of each working FirmaLife cellar.
 * The station already flood-fills that interior; barrels and pots are not climate receivers,
 * so they never hear about it on their own.
 */
public final class CellarTracker {
    private static final Map<Level, WorldCellars> WORLDS = new WeakHashMap<>();

    private CellarTracker() {}

    public static void sync(Level level, BlockPos stationPos) {
        if (level.isClientSide) {
            return;
        }
        if (!(level.getBlockEntity(stationPos) instanceof ClimateStationBlockEntity station)) {
            clear(level, stationPos);
            return;
        }
        final BlockState state = level.getBlockState(stationPos);
        final boolean active = state.hasProperty(ClimateStationBlock.STASIS)
            && state.getValue(ClimateStationBlock.STASIS)
            && ((ClimateStationAccess) station).jsdrinks$getType() == ClimateType.CELLAR;
        update(level, stationPos, active, ((ClimateStationAccess) station).jsdrinks$getPositions());
    }

    public static void clear(Level level, BlockPos stationPos) {
        if (level == null || level.isClientSide) {
            return;
        }
        update(level, stationPos, false, Set.of());
    }

    public static boolean isColdCellar(Level level, BlockPos pos) {
        final WorldCellars world = WORLDS.get(level);
        if (world == null) {
            return false;
        }
        final Integer count = world.counts.get(pos.asLong());
        if (count == null || count <= 0) {
            return false;
        }
        final float temperature = Climate.getAverageTemperature(level, pos);
        return temperature <= JSDConfig.CELLAR_MAX_TEMPERATURE.get();
    }

    /**
     * Decay speed at this block. A cold cellar multiplies by the TFC3 barrel-freezing coefficient.
     * A sealed barrel multiplies by its own coefficient as well, so the cellar always slows further.
     */
    public static float targetModifier(Level level, BlockPos pos, boolean sealed) {
        float modifier = sealed ? JSDConfig.SEALED_BARREL_MODIFIER.get().floatValue() : 1.0f;
        if (isColdCellar(level, pos)) {
            modifier *= JSDConfig.CELLAR_MODIFIER.get().floatValue();
        }
        return modifier;
    }

    public static boolean refresh(Level level, BlockPos pos, net.neoforged.neoforge.fluids.FluidStack fluid, boolean sealed) {
        if (level.isClientSide || fluid.isEmpty()) {
            return false;
        }
        return FluidSpoilageLogic.setModifier(fluid, targetModifier(level, pos, sealed));
    }

    private static void update(Level level, BlockPos stationPos, boolean active, Set<BlockPos> interior) {
        final WorldCellars world = WORLDS.computeIfAbsent(level, ignored -> new WorldCellars());
        final BlockPos key = stationPos.immutable();
        final long[] previous = world.byStation.remove(key);
        if (previous != null) {
            for (long packed : previous) {
                world.counts.compute(packed, (ignored, count) -> count == null || count <= 1 ? null : count - 1);
            }
        }
        if (!active || interior == null || interior.isEmpty()) {
            return;
        }
        final long[] next = new long[interior.size()];
        int index = 0;
        for (BlockPos pos : interior) {
            final long packed = pos.asLong();
            next[index++] = packed;
            world.counts.merge(packed, 1, Integer::sum);
        }
        world.byStation.put(key, next);
    }

    private static final class WorldCellars {
        private final Map<BlockPos, long[]> byStation = new HashMap<>();
        private final Map<Long, Integer> counts = new HashMap<>();
    }
}
