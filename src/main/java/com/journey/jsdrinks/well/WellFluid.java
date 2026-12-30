package com.journey.jsdrinks.well;

import net.minecraft.util.Mth;

public final class WellFluid {
    private WellFluid() {}

    public static double levelAt(double stored, long elapsedTicks, double perTick, double max) {
        return Mth.clamp(stored + elapsedTicks * perTick, 0.0, Math.max(0.0, max));
    }

    public static int millibucketsAvailable(double level, double costPerBucket) {
        if (costPerBucket <= 0.0 || level <= 0.0) {
            return 0;
        }
        return (int) (level / costPerBucket * 1000.0);
    }

    public static int millibucketsToFill(double level, double costPerBucket, int capacity) {
        return Math.min(millibucketsAvailable(level, costPerBucket), Math.max(capacity, 0));
    }

    public static double descent(double maxLevel, double level, int fillMb, double costPerBucket) {
        return maxLevel - level + fillMb * costPerBucket / 1000.0;
    }
}
