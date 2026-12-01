package com.deathbelow.shincolle.equip;

import java.util.List;

/**
 * One piece of ship equipment. Values are converted from the original mod's tables
 * (HP / 10, light and heavy attack / 2, anti-air and anti-sub / 10), then left as a starting point.
 *
 * @param id     registry name
 * @param kind   category (icon, shipyard group)
 * @param rarity material total (16..64 x 4 = 64..256) at which the shipyard rolls this item most often
 * @param stats  what it adds to the ship
 */
public record Equipment(String id, Kind kind, int rarity, Stats stats) {

    /** Equipment categories, with the shipyard's "typical total" and preferred material (original small-build table). */
    public enum Kind {
        ARMOR("equip_armor", 80, 1),
        FLARE("equip_flare", 80, 2),
        SEARCHLIGHT("equip_searchlight", 80, 0),
        COMPASS("equip_compass", 90, 0),
        GUN("equip_machinegun", 100, 2),
        SHELL("equip_ammo", 120, 2),
        SINGLE_CANNON("equip_cannon_single", 128, 2),
        TORPEDO("equip_torpedo", 160, 2),
        RADAR("equip_radar", 200, 0),
        TWIN_CANNON("equip_cannon_twin", 320, 2);

        public final String texture;
        public final int mean;
        /** Material slot that lowers the mean (0 Grudge, 1 Abyssium, 2 ammo, 3 Polymetal). */
        public final int preferred;

        Kind(String texture, int mean, int preferred) {
            this.texture = texture;
            this.mean = mean;
            this.preferred = preferred;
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
            new Equipment("abyssal_searchlight", Kind.SEARCHLIGHT, 128,  s(0,     0,     0,     -.06F, 0,     -.02F, 2,     .06F,  .10F,  -.10F, 0,     1F,    0,     0)));
}
