package com.deathbelow.shincolle;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Per-world settings (synced to players): found in the world's serverconfig folder. */
public final class ShinColleConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue SPAWN_ABYSSALS;
    public static final ModConfigSpec.DoubleValue FUEL_USE;
    public static final ModConfigSpec.DoubleValue BUILD_TIME;
    public static final ModConfigSpec.BooleanValue REDEPLOY_COSTS_XP;
    public static final ModConfigSpec.IntValue BOND_MINUTES;
    public static final ModConfigSpec.BooleanValue TIMEKEEPING;
    public static final ModConfigSpec.IntValue SPAWN_CHANCE;
    public static final ModConfigSpec.DoubleValue MOB_GRUDGE_CHANCE;
    public static final ModConfigSpec.IntValue PLANE_RECOVERY;
    public static final ModConfigSpec.IntValue SPAWN_MAX_NEARBY;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        SPAWN_ABYSSALS = b.comment("Wild abyssal ships spawn on the ocean.").define("spawnAbyssals", true);
        SPAWN_CHANCE = b.comment("Chance (%) that an ocean spawn attempt is allowed. Higher = more abyssals.")
                .defineInRange("abyssalSpawnChance", 25, 0, 100);
        SPAWN_MAX_NEARBY = b.comment("No new abyssal spawns while this many wild ones are within 64 blocks.")
                .defineInRange("abyssalMaxNearby", 4, 0, 64);
        MOB_GRUDGE_CHANCE = b.comment("Chance (%) that a hostile mob killed by a player or a ship drops one Grudge.")
                .defineInRange("mobGrudgeChance", 2.0, 0.0, 100.0);
        PLANE_RECOVERY = b.comment("Seconds for a carrier to replace one lost fighter and one lost bomber (shorter with fire-rate gear).")
                .defineInRange("planeRecoverySeconds", 120, 1, 1800);
        FUEL_USE = b.comment("How fast ships burn grudge (1 = normal, 0 = never).").defineInRange("fuelUse", 1.0, 0.0, 10.0);
        BUILD_TIME = b.comment("Shipyard build time multiplier (0.1 = ten times faster).").defineInRange("buildTime", 1.0, 0.01, 10.0);
        REDEPLOY_COSTS_XP = b.comment("Redeploying a sunk ship from her shipwreck costs experience levels.").define("redeployCostsXp", true);
        TIMEKEEPING = b.comment("A ship near you announces each in-game hour (only while time passes).").define("timekeeping", true);
        BOND_MINUTES = b.comment("Minutes near you for +1% bond.").defineInRange("bondMinutes", 2, 1, 60);
        SPEC = b.build();
    }

    /** Safe before the config file has loaded (returns the default). */
    public static double get(ModConfigSpec.DoubleValue v) {
        return SPEC.isLoaded() ? v.get() : v.getDefault();
    }

    public static boolean get(ModConfigSpec.BooleanValue v) {
        return SPEC.isLoaded() ? v.get() : v.getDefault();
    }

    public static int get(ModConfigSpec.IntValue v) {
        return SPEC.isLoaded() ? v.get() : v.getDefault();
    }

    private ShinColleConfig() {}
}
