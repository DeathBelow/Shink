package com.deathbelow.shincolle.equip;

import java.util.List;

/**
 * One piece of ship equipment. Values are converted from the original mod's tables
 * (HP / 10, light and heavy attack / 2, anti-air and anti-sub / 10), then left as a starting point.
 *
 * @param id     registry name
 * @param kind   category (icon, shipyard group)
 * @param rarity material total at which the shipyard rolls this item most often
 *               (Vent: 16..64 x 4 = 64..256; Large Shipyard: 100..1000 x 4 = 400..4000)
 * @param stats  what it adds to the ship
 */
public record Equipment(String id, Kind kind, int rarity, Stats stats) {

    /**
     * Equipment categories, with the shipyard's "typical total" and preferred material
     * (original small- and large-build tables). Large kinds come only from the Large Shipyard.
     */
    public enum Kind {
        // Vent (small build)
        ARMOR("equip_armor", 80, 1, false),
        FLARE("equip_flare", 80, 2, false),
        SEARCHLIGHT("equip_searchlight", 80, 0, false),
        COMPASS("equip_compass", 90, 0, false),
        GUN("equip_machinegun", 100, 2, false),
        SHELL("equip_ammo", 120, 2, false),
        SINGLE_CANNON("equip_cannon_single", 128, 2, false),
        TORPEDO("equip_torpedo", 160, 2, false),
        RADAR("equip_radar", 200, 0, false),
        TWIN_CANNON("equip_cannon_twin", 320, 2, false),
        DRUM("equip_drum", 100, 1, false),
        PUMP("equip_pump", 180, 1, false),
        // Large Shipyard (large build)
        HEAVY_ARMOR("equip_armor", 500, 1, true),
        HEAVY_GUN("equip_machinegun", 800, 2, true),
        HEAVY_SHELL("equip_ammo", 1000, 2, true),
        HEAVY_TORPEDO("equip_torpedo", 1200, 2, true),
        TURBINE("equip_turbine", 1400, 0, true),
        HEAVY_TWIN_CANNON("equip_cannon_twin", 1600, 2, true),
        HEAVY_RADAR("equip_radar", 2000, 0, true),
        HEAVY_TURBINE("equip_turbine", 3200, 0, true),
        TRIPLE_CANNON("equip_cannon_triple", 4400, 2, true),
        // Carrier aircraft (Large Shipyard; only carriers can fit them)
        TORPEDO_BOMBER("equip_airplane0", 1800, 3, true),
        FIGHTER("equip_airplane1", 1500, 3, true),
        DIVE_BOMBER("equip_airplane2", 2200, 3, true),
        RECON("equip_airplane3", 2600, 0, true),
        // Flight-deck catapults (Large Shipyard; carriers only): more planes in the air
        CATAPULT("equip_catapult", 2400, 1, true);

        /** Only carriers can fit these. */
        public boolean carrierOnly() {
            return aircraft() || this == CATAPULT;
        }

        public boolean aircraft() {
            return this == TORPEDO_BOMBER || this == FIGHTER || this == DIVE_BOMBER || this == RECON;
        }

        public final String texture;
        public final int mean;
        /** Material slot that lowers the mean (0 Grudge, 1 Abyssium, 2 ammo, 3 Polymetal). */
        public final int preferred;
        public final boolean large;

        Kind(String texture, int mean, int preferred, boolean large) {
            this.texture = texture;
            this.mean = mean;
            this.preferred = preferred;
            this.large = large;
        }
    }

    /**
     * Bonuses. Fractions are 0.1 = 10%.
     *
     * @param hp        max health
     * @param firepower light-gun damage per shot
     * @param heavy     heavy-shell damage
     * @param defense   fraction of incoming damage blocked
     * @param fireRate  faster firing (interval / (1 + fireRate))
     * @param speed     movement speed (fraction of base, usually negative: heavy gear slows her)
     * @param range     blocks
     * @param crit      chance of a 1.5x hit
     * @param accuracy  added to the hit chance
     * @param dodge     chance to avoid a hit completely
     * @param antiAir   extra damage against flying targets
     * @param antiSub   extra damage against targets in water
     * @param knockback knockback resistance
     * @param xp        extra experience from kills
     */
    public record Stats(float hp, float firepower, float heavy, float defense, float fireRate, float speed, float range,
                        float crit, float accuracy, float dodge, float antiAir, float antiSub, float knockback, float xp) {
        public static final Stats NONE = new Stats(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);

        public Stats plus(Stats o) {
            return new Stats(hp + o.hp, firepower + o.firepower, heavy + o.heavy, defense + o.defense, fireRate + o.fireRate,
                    speed + o.speed, range + o.range, crit + o.crit, accuracy + o.accuracy, dodge + o.dodge,
                    antiAir + o.antiAir, antiSub + o.antiSub, knockback + o.knockback, xp + o.xp);
        }
    }

    /** Twin mounts can fire twice per trigger pull. */
    public static float doubleShotChance(Equipment e) {
        return switch (e.kind) {
            case TWIN_CANNON -> 0.12F;
            case HEAVY_TWIN_CANNON -> 0.18F;
            default -> 0F;
        };
    }

    /** Triple (and quadruple) turrets can fire three times per trigger pull. */
    public static float tripleShotChance(Equipment e) {
        if (e.kind != Kind.TRIPLE_CANNON) {
            return 0F;
        }
        return e.id.equals("cannon_15in_quad") ? 0.2F : 0.15F;
    }

    /** Cluster bombs: heavy shells drop bomblets along their arc. */
    public static boolean isClusterBomb(Equipment e) {
        return e.id.equals("shell_cluster_bomb");
    }

    /** Faster health recovery (original "HP regen" column): anti-torpedo bulges and belt armor. */
    public static float regenBonus(Equipment e) {
        return switch (e.id) {
            case "torpedo_bulge_s", "belt_armor" -> 0.10F;
            case "torpedo_bulge_m" -> 0.15F;
            case "torpedo_bulge_l" -> 0.30F;
            default -> 0F;
        };
    }

    /** Carrier capacity: fighters add 2 fighters in the air, bombers 1 bomber. */
    public static int extraFighters(Equipment e) {
        return switch (e.id) {
            case "catapult_f_mk2", "catapult_h" -> 1;
            case "catapult_c", "catapult_electromagnetic" -> 2;
            default -> e.kind == Kind.FIGHTER ? 2 : 0;
        };
    }

    public static int extraBombers(Equipment e) {
        return switch (e.id) {
            case "catapult_h", "catapult_c" -> 1;
            case "catapult_electromagnetic" -> 2;
            default -> e.kind == Kind.TORPEDO_BOMBER || e.kind == Kind.DIVE_BOMBER ? 1 : 0;
        };
    }

    /** Torpedoes turn heavy attacks on the water into torpedo runs. */
    public static boolean isTorpedo(Equipment e) {
        return e.kind == Kind.TORPEDO || e.kind == Kind.HEAVY_TORPEDO;
    }

    private static Stats s(float hp, float fp, float heavy, float def, float rate, float spd, float rng,
                           float crit, float acc, float dodge, float aa, float asw, float kb, float xp) {
        return new Stats(hp, fp, heavy, def, rate, spd, rng, crit, acc, dodge, aa, asw, kb, xp);
    }

    //                                                                    hp     fp     heavy  def    rate   spd    rng    crit   acc    dodge  aa     asw    kb     xp
    public static final List<Equipment> ALL = List.of(
            // single cannons
            new Equipment("cannon_5in_single", Kind.SINGLE_CANNON, 64,   s(0,     1F,    0,     0,     .1F,   -.01F, 1,     0,     0,     0,     0,     0,     0,     0)),
            new Equipment("cannon_6in_single", Kind.SINGLE_CANNON, 192,  s(0,     1.5F,  0,     0,     .1F,   -.02F, 1,     0,     0,     0,     0,     0,     0,     0)),
            new Equipment("coastal_gun_5in", Kind.SINGLE_CANNON, 256,    s(3,     2F,    0,     .04F,  .1F,   -.04F, 1,     0,     0,     0,     0,     0,     0,     0)),
            // twin cannons
            new Equipment("cannon_5in_twin", Kind.TWIN_CANNON, 64,       s(0,     2F,    0,     0,     .2F,   -.06F, 1,     0,     0,     0,     0,     0,     0,     0)),
            new Equipment("cannon_6in_twin_rapid", Kind.TWIN_CANNON, 128, s(0,     2.5F,  0,     0,     .4F,   -.08F, 1,     0,     0,     0,     0,     0,     0,     0)),
            new Equipment("cannon_8in_twin_long", Kind.TWIN_CANNON, 192, s(0,     2F,    0,     0,     .2F,   -.10F, 3,     0,     0,     0,     0,     0,     0,     0)),
            new Equipment("cannon_5in_twin_dp", Kind.TWIN_CANNON, 205,   s(0,     2.5F,  0,     0,     .25F,  -.12F, 1,     0,     0,     0,     2F,    0,     0,     0)),
            new Equipment("cannon_12_5in_twin", Kind.TWIN_CANNON, 256,   s(0,     3.5F,  0,     0,     .2F,   -.15F, 1.5F,  0,     0,     0,     0,     0,     0,     0)),
            // anti-air guns
            new Equipment("gun_3in_ha", Kind.GUN, 64,                    s(0,     .5F,   0,     0,     0,     -.02F, 0,     0,     0,     0,     .8F,   0,     0,     0)),
            new Equipment("gun_5in_ha", Kind.GUN, 128,                   s(0,     1F,    0,     0,     0,     -.02F, 0,     0,     0,     0,     1.2F,  0,     0,     0)),
            new Equipment("machine_gun_12_7mm", Kind.GUN, 205,           s(0,     0,     0,     0,     0,     -.03F, 0,     0,     0,     0,     1.8F,  0,     0,     0)),
            new Equipment("machine_gun_20mm", Kind.GUN, 256,             s(0,     0,     0,     0,     0,     -.04F, 0,     0,     0,     0,     2.5F,  0,     0,     0)),
            // torpedoes
            new Equipment("torpedo_21in_mk1", Kind.TORPEDO, 64,          s(0,     0,     3,     0,     0,     -.08F, 0,     .03F,  0,     0,     0,     .8F,   0,     0)),
            new Equipment("torpedo_21in_mk2", Kind.TORPEDO, 154,         s(0,     0,     6F,    0,     0,     -.12F, .5F,   .05F,  0,     0,     0,     1.2F,  0,     0)),
            new Equipment("torpedo_22in_mk2", Kind.TORPEDO, 256,         s(0,     0,     9F,    0,     .1F,   -.16F, .5F,   .07F,  0,     0,     0,     1.8F,  0,     0)),
            // armor
            new Equipment("abyssal_armor", Kind.ARMOR, 64,               s(8,     0,     0,     .12F,  0,     -.16F, 0,     0,     0,     0,     0,     0,     .1F,   0)),
            new Equipment("torpedo_bulge_s", Kind.ARMOR, 128,            s(18,    0,     0,     .02F,  0,     -.12F, 0,     0,     0,     .04F,  0,     0,     .1F,   0)),
            new Equipment("torpedo_bulge_m", Kind.ARMOR, 192,            s(26,    0,     0,     .03F,  0,     -.14F, 0,     0,     0,     .06F,  0,     0,     .12F,  0)),
            new Equipment("belt_armor", Kind.ARMOR, 256,                 s(10,    0,     0,     .16F,  0,     -.22F, 0,     0,     0,     0,     0,     0,     .2F,   0)),
            // radar / sonar
            new Equipment("air_radar_mk1", Kind.RADAR, 64,               s(0,     1F,    0,     .03F,  0,     -.08F, 1,     0,     .05F,  .02F,  1.2F,  0,     0,     0)),
            new Equipment("air_radar_mk2", Kind.RADAR, 115,              s(0,     1.5F,  0,     .06F,  0,     -.10F, 2,     .02F,  .10F,  .02F,  1.8F,  0,     0,     0)),
            new Equipment("surface_radar_mk1", Kind.RADAR, 166,          s(0,     1F,    1.5F,  .03F,  0,     -.08F, 1,     0,     .05F,  .02F,  0,     0,     0,     0)),
            new Equipment("surface_radar_mk2", Kind.RADAR, 218,          s(0,     1.5F,  2F,    .06F,  0,     -.10F, 2,     .02F,  .10F,  .02F,  0,     0,     0,     0)),
            new Equipment("abyssal_sonar", Kind.RADAR, 256,              s(0,     0,     3F,    .03F,  0,     -.06F, 1,     .02F,  .05F,  .03F,  0,     2.4F,  0,     0)),
            // shells
            new Equipment("shell_type91_ap", Kind.SHELL, 128,            s(0,     3F,    0,     0,     0,     -.02F, 2,     .03F,  .02F,  0,     0,     0,     0,     0)),
            new Equipment("shell_anti_air", Kind.SHELL, 128,             s(0,     1F,    0,     0,     0,     -.02F, 4,     0,     .06F,  0,     2F,    0,     0,     0)),
            // misc
            new Equipment("abyssal_compass", Kind.COMPASS, 128,          s(0,     0,     0,     0,     0,     -.01F, 2,     0,     .05F,  0,     0,     0,     0,     .5F)),
            new Equipment("abyssal_flare", Kind.FLARE, 128,              s(0,     .5F,   0,     0,     0,     -.02F, 2,     .04F,  .05F,  0,     0,     .5F,   0,     0)),
            new Equipment("abyssal_searchlight", Kind.SEARCHLIGHT, 128,  s(0,     0,     0,     -.06F, 0,     -.02F, 2,     .06F,  .10F,  -.10F, 0,     1F,    0,     0)),
            // logistics: the drum hauls more at a crane, the pumps fill buckets and Ship Tanks from the sea
            new Equipment("drum_canister", Kind.DRUM, 96,                s(0,     0,     0,     0,     0,     -.04F, 0,     0,     0,     0,     0,     0,     0,     0)),
            new Equipment("pumps_station", Kind.PUMP, 192,               s(0,     0,     0,     0,     0,     -.06F, 0,     0,     0,     0,     0,     0,     0,     0)),
            // ---- Large Shipyard ----
            // heavy twin cannons
            new Equipment("cannon_14in_twin", Kind.HEAVY_TWIN_CANNON, 1000,   s(0, 4.5F, 0, 0, .2F, -.18F, 2, 0, 0, 0, 0, 0, 0, 0)),
            new Equipment("cannon_16in_twin", Kind.HEAVY_TWIN_CANNON, 2400,   s(0, 6F, 0, 0, .2F, -.24F, 2, 0, 0, 0, 0, 0, 0, 0)),
            new Equipment("cannon_20in_twin", Kind.HEAVY_TWIN_CANNON, 4000,   s(0, 7.5F, 0, 0, .2F, -.30F, 2.5F, 0, 0, 0, 0, 0, 0, 0)),
            // triple / quadruple cannons
            new Equipment("cannon_8in_triple", Kind.TRIPLE_CANNON, 1000,      s(0, 4.5F, 0, 0, .4F, -.25F, 1.5F, 0, 0, 0, 0, 0, 0, 0)),
            new Equipment("cannon_12in_triple", Kind.TRIPLE_CANNON, 2200,     s(0, 6F, 0, 0, .4F, -.28F, 1.5F, 0, 0, 0, 0, 0, 0, 0)),
            new Equipment("fortress_gun_15in", Kind.TRIPLE_CANNON, 2500,      s(14, 3F, 0, .06F, .2F, -.32F, 1.5F, 0, 0, 0, 0, 0, 0, 0)),
            new Equipment("cannon_16in_triple", Kind.TRIPLE_CANNON, 3500,     s(0, 7.5F, 0, 0, .4F, -.32F, 2, 0, 0, 0, 0, 0, 0, 0)),
            new Equipment("cannon_15in_quad", Kind.TRIPLE_CANNON, 4000,       s(0, 9F, 0, 0, .6F, -.40F, 2, 0, 0, 0, 0, 0, 0, 0)),
            // autocannons
            new Equipment("autocannon_40mm_twin", Kind.HEAVY_GUN, 1000,       s(0, 0, 0, 0, 0, -.05F, 0, .01F, 0, 0, 3.5F, 0, 0, 0)),
            new Equipment("autocannon_40mm_quad", Kind.HEAVY_GUN, 2400,       s(0, 0, 0, 0, 0, -.08F, 0, .02F, 0, 0, 4.8F, 0, 0, 0)),
            new Equipment("dp_gun_4in_twin_cic", Kind.HEAVY_GUN, 4000,        s(0, 1.5F, 0, 0, 0, -.10F, 2, .04F, .06F, 0, 6.5F, 0, 0, 0)),
            // abyssal torpedoes
            new Equipment("torpedo_cuttlefish", Kind.HEAVY_TORPEDO, 1000,     s(0, 0, 12.5F, 0, .1F, -.20F, 1, .09F, 0, 0, 0, 2.4F, 0, 0)),
            new Equipment("torpedo_high_speed", Kind.HEAVY_TORPEDO, 2500,     s(0, 0, 16F, 0, .14F, -.25F, 1.3F, .11F, 0, 0, 0, 3.2F, 0, 0)),
            new Equipment("torpedo_high_speed_mod2", Kind.HEAVY_TORPEDO, 3600, s(0, 0, 20F, 0, .18F, -.30F, 1.6F, .15F, .06F, 0, 0, 4.5F, 0, 0)),
            new Equipment("torpedo_ambush", Kind.HEAVY_TORPEDO, 4000,         s(0, 0, 24F, 0, .2F, -.35F, 2, .2F, .06F, 0, 0, 6F, 0, 0)),
            // abyssal radar
            new Equipment("abyssal_air_radar", Kind.HEAVY_RADAR, 1000,        s(0, 2F, 0, .10F, 0, -.12F, 2, .03F, .15F, .04F, 2.4F, 0, 0, 0)),
            new Equipment("abyssal_surface_radar", Kind.HEAVY_RADAR, 2000,    s(0, 1.5F, 2.5F, .10F, 0, -.12F, 2, .03F, .15F, .04F, 0, 0, 0, 0)),
            new Equipment("abyssal_sonar_mk2", Kind.HEAVY_RADAR, 3200,        s(0, 0, 4.5F, .06F, 0, -.08F, 1, .04F, .10F, .04F, 0, 3.2F, 0, 0)),
            new Equipment("abyssal_fcs_cic", Kind.HEAVY_RADAR, 4000,          s(0, 2F, 3F, .12F, 0, -.12F, 3, .06F, .18F, .08F, 2.4F, 2.4F, 0, 0)),
            // engines: the only gear that makes a ship faster
            new Equipment("abyssal_boiler", Kind.TURBINE, 1000,               s(0, 0, 0, 0, 0, .12F, 0, 0, 0, .06F, 0, 0, 0, 0)),
            new Equipment("improved_abyssal_turbine", Kind.TURBINE, 4000,     s(0, 0, 0, 0, 0, .16F, 0, 0, 0, .08F, 0, 0, 0, 0)),
            new Equipment("enhanced_abyssal_boiler", Kind.HEAVY_TURBINE, 2000, s(0, 0, 0, 0, 0, .20F, 0, 0, 0, .10F, 0, 0, 0, 0)),
            new Equipment("grudge_engine", Kind.HEAVY_TURBINE, 3000,          s(0, 0, 0, 0, 0, .24F, 0, 0, 0, .12F, 0, 0, 0, 0)),
            new Equipment("grudge_engine_new", Kind.HEAVY_TURBINE, 4400,      s(0, 0, 0, 0, 0, .28F, 0, 0, 0, .14F, 0, 0, 0, 0)),
            // heavy armor
            new Equipment("torpedo_bulge_l", Kind.HEAVY_ARMOR, 1000,          s(34, 0, 0, .04F, 0, -.18F, 0, 0, 0, .08F, 0, 0, .15F, 0)),
            new Equipment("heavy_abyssal_armor", Kind.HEAVY_ARMOR, 2000,      s(10, 0, 0, .20F, 0, -.28F, 0, 0, 0, 0, 0, 0, .25F, 0)),
            new Equipment("protection_bulkhead", Kind.HEAVY_ARMOR, 4000,      s(12, 0, 0, .24F, 0, -.35F, 0, 0, 0, 0, 0, 0, .3F, 0)),
            // special shells
            new Equipment("shell_type1_ap", Kind.HEAVY_SHELL, 1000,           s(0, 4F, 0, 0, 0, -.04F, 2, .06F, .04F, 0, 0, 0, 0, 0)),
            new Equipment("shell_type3", Kind.HEAVY_SHELL, 2000,              s(0, 2F, 0, 0, 0, -.04F, 4, 0, .10F, 0, 6F, 0, 0, 0)),
            new Equipment("shell_cluster_bomb", Kind.HEAVY_SHELL, 4000,       s(0, 0, 8F, 0, -.3F, -.01F, -2, 0, 0, 0, 0, 0, 0, 0)),
            new Equipment("shell_depleted_uranium", Kind.HEAVY_SHELL, 4500,   s(0, 6F, 0, 0, 0, -.06F, 3, .09F, .06F, 0, 0, 0, 0, 0)),
            // carrier aircraft: fighters strengthen the light wing (and anti-air), bombers the heavy wing
            new Equipment("torpedo_bomber_mk1", Kind.TORPEDO_BOMBER, 1200,     s(0, 0, 3F, 0, 0, 0, 1, 0, 0, 0, 0, 2F, 0, 0)),
            new Equipment("torpedo_bomber_mk2", Kind.TORPEDO_BOMBER, 1800,     s(0, 0, 4.5F, 0, 0, 0, 1, 0, .02F, 0, 0, 3F, 0, 0)),
            new Equipment("torpedo_bomber_mk3", Kind.TORPEDO_BOMBER, 2400,     s(0, 0, 6F, 0, 0, 0, 2, 0, .03F, 0, 0, 4F, 0, 0)),
            new Equipment("avenger", Kind.TORPEDO_BOMBER, 3200,                s(0, 0, 8F, 0, .05F, 0, 2, .03F, .04F, 0, 0, 5F, 0, 0)),
            new Equipment("avenger_kai", Kind.TORPEDO_BOMBER, 4000,            s(0, 0, 10F, 0, .1F, 0, 3, .05F, .05F, 0, 0, 6F, 0, 0)),
            new Equipment("fighter_mk1", Kind.FIGHTER, 1000,                   s(0, 1.5F, 0, 0, 0, 0, 1, 0, 0, 0, 2F, 0, 0, 0)),
            new Equipment("fighter_mk2", Kind.FIGHTER, 1500,                   s(0, 2F, 0, 0, .05F, 0, 1, 0, .02F, 0, 3F, 0, 0, 0)),
            new Equipment("fighter_mk3", Kind.FIGHTER, 2000,                   s(0, 2.5F, 0, 0, .05F, 0, 2, 0, .03F, .02F, 4F, 0, 0, 0)),
            new Equipment("flying_fish_fighter", Kind.FIGHTER, 2600,           s(0, 3F, 0, 0, .1F, 0, 2, .03F, .03F, .03F, 5F, 0, 0, 0)),
            new Equipment("hellcat", Kind.FIGHTER, 3200,                       s(0, 3.5F, 0, 0, .1F, 0, 2, .04F, .04F, .04F, 6F, 0, 0, 0)),
            new Equipment("hellcat_kai", Kind.FIGHTER, 3800,                   s(0, 4F, 0, 0, .15F, 0, 3, .05F, .05F, .05F, 7F, 0, 0, 0)),
            new Equipment("bearcat", Kind.FIGHTER, 4200,                       s(0, 4.5F, 0, 0, .2F, 0, 3, .06F, .06F, .06F, 8F, 0, 0, 0)),
            new Equipment("dive_bomber_mk1", Kind.DIVE_BOMBER, 1400,           s(0, 0, 3.5F, 0, 0, 0, 1, .03F, 0, 0, 0, 0, 0, 0)),
            new Equipment("dive_bomber_mk2", Kind.DIVE_BOMBER, 2000,           s(0, 0, 5F, 0, 0, 0, 1, .05F, .02F, 0, 0, 0, 0, 0)),
            new Equipment("flying_fish_dive_bomber", Kind.DIVE_BOMBER, 2800,   s(0, 0, 7F, 0, .05F, 0, 2, .07F, .03F, 0, 1F, 0, 0, 0)),
            new Equipment("hell_diver", Kind.DIVE_BOMBER, 3400,                s(0, 0, 8.5F, 0, .05F, 0, 2, .08F, .04F, 0, 1F, 0, 0, 0)),
            new Equipment("hell_diver_kai", Kind.DIVE_BOMBER, 4000,            s(0, 0, 10F, 0, .1F, 0, 3, .1F, .05F, 0, 2F, 0, 0, 0)),
            new Equipment("recon_plane", Kind.RECON, 2000,                     s(0, 0, 0, 0, 0, 0, 6, .04F, .10F, .03F, 0, 0, 0, .05F)),
            new Equipment("flying_fish_recon_plane", Kind.RECON, 3200,         s(0, 0, 0, 0, 0, 0, 8, .06F, .15F, .05F, 0, 0, 0, .1F)),
            // catapults (planes in the air: see extraFighters / extraBombers)
            new Equipment("catapult_f_mk2", Kind.CATAPULT, 1200,               s(0, 0, 0, 0, 0, -.02F, 0, 0, 0, 0, 0, 0, 0, 0)),
            new Equipment("catapult_h", Kind.CATAPULT, 2200,                   s(0, 0, 0, 0, 0, -.03F, 0, 0, 0, 0, 0, 0, 0, 0)),
            new Equipment("catapult_c", Kind.CATAPULT, 3200,                   s(0, 0, 0, 0, 0, -.04F, 0, 0, 0, 0, 0, 0, 0, 0)),
            new Equipment("catapult_electromagnetic", Kind.CATAPULT, 4200,     s(0, 0, 0, 0, .1F, -.04F, 0, 0, 0, 0, 0, 0, 0, 0)));
}
