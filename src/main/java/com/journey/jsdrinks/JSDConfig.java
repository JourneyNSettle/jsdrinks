package com.journey.jsdrinks;

import net.neoforged.neoforge.common.ModConfigSpec;

public class JSDConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue TEA_BUSH_TRANSFORM_YEARS;
    public static final ModConfigSpec.IntValue TEA_FRUIT_REGROWTH_DAYS;
    public static final ModConfigSpec.IntValue COFFEE_FRUIT_REGROWTH_DAYS;
    public static final ModConfigSpec.DoubleValue TEA_FROST_KILL_TEMP;
    public static final ModConfigSpec.DoubleValue COFFEE_FROST_KILL_TEMP;
    public static final ModConfigSpec.DoubleValue SEALED_BARREL_MODIFIER;
    public static final ModConfigSpec.DoubleValue CELLAR_MODIFIER;
    public static final ModConfigSpec.DoubleValue CELLAR_MAX_TEMPERATURE;
    public static final ModConfigSpec.IntValue MIN_DEPTH;
    public static final ModConfigSpec.DoubleValue BUCKET_COST;
    public static final ModConfigSpec.DoubleValue REFILL_PER_TICK;
    public static final ModConfigSpec.DoubleValue RAISE_PER_TICK;
    public static final ModConfigSpec.IntValue CRANK_TICKS;
    public static final ModConfigSpec.DoubleValue UNLINK_DISTANCE;
    public static final ModConfigSpec.IntValue SCAN_INTERVAL;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("tea_bush");
        TEA_BUSH_TRANSFORM_YEARS = builder
            .comment(
                "Number of TFC calendar years without any harvest before a tea bush",
                "irreversibly transforms into a tea tree.",
                "With defaultMonthLength=30 one year ≈ 360 game-days."
            )
            .defineInRange("transformYears", 2, 1, 100);
        builder.pop();

        builder.push("fruit_regrowth");
        TEA_FRUIT_REGROWTH_DAYS = builder
            .comment(
                "Number of TFC calendar days after harvest before a tea plant",
                "can transition from FLOWERING back to FRUITING.",
                "Applies to both tea bushes and tea tree leaves."
            )
            .defineInRange("teaRegrowthDays", 3, 1, 60);
        COFFEE_FRUIT_REGROWTH_DAYS = builder
            .comment(
                "Number of TFC calendar days after harvest before a coffee tree",
                "can transition from FLOWERING back to FRUITING."
            )
            .defineInRange("coffeeRegrowthDays", 8, 1, 60);
        builder.pop();

        builder.push("frost");
        TEA_FROST_KILL_TEMP = builder
            .comment(
                "Instant temperature (°C) at or below which tea bushes and trees die.",
                "Default: -5.0 (tolerates light frost)."
            )
            .defineInRange("teaFrostKillTemp", -5.0, -50.0, 10.0);
        COFFEE_FROST_KILL_TEMP = builder
            .comment(
                "Instant temperature (°C) at or below which coffee trees die.",
                "Default: 0.0 (cannot survive any sub-zero temperature)."
            )
            .defineInRange("coffeeFrostKillTemp", 0.0, -50.0, 10.0);
        builder.pop();

        builder.push("spoilage");
        SEALED_BARREL_MODIFIER = builder
            .comment(
                "Decay speed of a spoilable fluid while the barrel holding it is sealed.",
                "Values below 1 stretch the time still left. 0.5 doubles the remaining life.",
                "Opening the barrel puts the speed back to normal."
            )
            .defineInRange("sealedBarrelModifier", 0.5, 0.05, 1.0);
        CELLAR_MODIFIER = builder
            .comment(
                "Extra decay speed while a spoilable fluid sits in a working FirmaLife cellar",
                "whose average temperature is at or below cellarMaxTemperature.",
                "This is the TFC3 barrel-freezing coefficient (0.6): remaining life is multiplied by 1/0.6.",
                "It stacks with the sealed-barrel coefficient, so a sealed barrel in a cold cellar uses both."
            )
            .defineInRange("cellarModifier", 0.6, 0.05, 1.0);
        CELLAR_MAX_TEMPERATURE = builder
            .comment(
                "Average temperature (°C) at or below which the cellar bonus applies.",
                "Matches the TFC3 cellar threshold of 0."
            )
            .defineInRange("cellarMaxTemperature", 0.0, -50.0, 40.0);
        builder.pop();

        builder.push("well");
        MIN_DEPTH = builder
            .comment(
                "Blocks from the open cell under the well down to the water.",
                "Counted from the well itself, not from a fixed world height."
            )
            .defineInRange("minDepth", 12, 1, 256);
        BUCKET_COST = builder
            .comment("How many well levels one 1000 mB costs. The level refills over time.")
            .defineInRange("bucketCost", 0.25, 0.01, 64.0);
        REFILL_PER_TICK = builder
            .comment("Well levels restored each player tick, up to the shaft depth.")
            .defineInRange("refillPerTick", 3.0, 0.0, 1000.0);
        RAISE_PER_TICK = builder
            .comment("Blocks the crank lifts a container each tick. Barrels rise at half this speed.")
            .defineInRange("raisePerTick", 0.1125, 0.01, 2.0);
        CRANK_TICKS = builder
            .comment("Length of one crank turn, in ticks. A second click during the turn does nothing.")
            .defineInRange("crankTicks", 20, 1, 200);
        UNLINK_DISTANCE = builder
            .comment("The tied container drops its link if the player walks farther than this, in blocks.")
            .defineInRange("unlinkDistance", 8.0, 1.0, 64.0);
        SCAN_INTERVAL = builder
            .comment("Ticks between full shaft scans. A neighbor change also scans on the next tick.")
            .defineInRange("scanInterval", 1200, 20, 72000);
        builder.pop();

        SPEC = builder.build();
    }

    public static double unlinkDistanceSqr() {
        double distance = UNLINK_DISTANCE.get();
        return distance * distance;
    }
}
