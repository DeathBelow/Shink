package com.deathbelow.shincolle.entity;

/**
 * Fleet formations (original five), each with where the ships sail and what it changes.
 * Offsets are in blocks: x to the right, z forward, relative to the fleet's anchor (you, or the guard point)
 * and its heading. Needs at least {@link #MIN_SHIPS} ships in the fleet.
 *
 * @param damage    damage multiplier
 * @param fireRate  fire-rate multiplier
 * @param defense   added defense share
 * @param dodge     added evasion
 * @param accuracy  added hit chance
 * @param speed     added movement (share of base)
 * @param antiAir   anti-air multiplier
 * @param antiSub   anti-sub multiplier
 */
public record Formation(String key, float damage, float fireRate, float defense, float dodge, float accuracy,
                        float speed, float antiAir, float antiSub, double[][] slots) {
    public static final int MIN_SHIPS = 3, MAX_SHIPS = 6;

    public static final Formation[] ALL = {
            new Formation("none", 1F, 1F, 0F, 0F, 0F, 0F, 1F, 1F, new double[0][]),
            // Artillery: hits hard, guarded poorly.
            new Formation("line_ahead", 1.3F, 1.1F, -0.10F, 0.05F, 0.05F, 0.05F, 1F, 0.5F,
                    new double[][] {{0, -3}, {0, -5.5}, {0, -8}, {0, -10.5}, {0, -13}, {0, -15.5}}),
            // Cruising: a bit of everything.
            new Formation("double_line", 1.15F, 1.05F, 0F, -0.05F, 0.10F, 0F, 1.2F, 1F,
                    new double[][] {{-1.5, -3}, {1.5, -3}, {-1.5, -5.5}, {1.5, -5.5}, {-1.5, -8}, {1.5, -8}}),
            // Air defense: tough and great against flyers, weaker guns.
            new Formation("diamond", 0.8F, 1F, 0.15F, -0.10F, 0F, -0.05F, 2F, 1F,
                    new double[][] {{0, -3}, {-2.5, -5.5}, {2.5, -5.5}, {0, -8}, {0, -5.5}, {-5, -5.5}}),
            // Charge: fast and evasive.
            new Formation("echelon", 1.05F, 1F, -0.05F, 0.15F, 0F, 0.15F, 0.3F, 0.8F,
                    new double[][] {{-2, -2}, {-4, -4}, {-6, -6}, {-8, -8}, {-10, -10}, {-12, -12}}),
            // Anti-submarine: sturdy, strong against targets in the water.
            new Formation("line_abreast", 0.9F, 0.9F, 0.10F, -0.05F, -0.05F, 0.05F, 1F, 1.75F,
                    new double[][] {{-6.25, -3}, {-3.75, -3}, {-1.25, -3}, {1.25, -3}, {3.75, -3}, {6.25, -3}})};

    public static Formation get(int id) {
        return id >= 0 && id < ALL.length ? ALL[id] : ALL[0];
    }
}
