package com.deathbelow.shincolle.block;

import com.deathbelow.shincolle.ModItems;
import com.deathbelow.shincolle.equip.Equipment;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Small Shipyard rules, after the original SmallRecipes / ShipCalc / EquipCalc:
 * - each of the 4 materials needs 16..64; all of each stack goes in
 * - build time grows with the total (64 mats = 1 min ... 256 mats = 8 min of fuel)
 * - the ship is rolled from the material mix: every ship has a "typical total" (mean),
 *   lowered by the amount of its preferred material; the closer the total, the likelier.
 */
public final class ShipyardRecipes {
    public static final int MIN_AMOUNT = 16;
    public static final int MAX_AMOUNT = 64;
    /** Material slot order. */
    public static final int GRUDGE = 0, ABYSSIUM = 1, AMMO = 2, POLYMETAL = 3;

    private static final int BASE_TICKS = 1200;            // 1 min at 4 x 16 materials
    private static final int TICKS_PER_EXTRA_MAT = 44;     // +7 min across the extra 192 materials
    private static final double SIGMA = 40.0;

    // ---- Large Shipyard: 100..1000 of each material from its stock, 4..12 minutes ----
    public static final int LARGE_MIN = 100, LARGE_MAX = 1000;
    private static final int LARGE_BASE_TICKS = 4800;
    private static final double LARGE_TICKS_PER_EXTRA_MAT = 9600.0 / 3600.0;
    /** The large build works on totals of 400..4000, i.e. 15.625x the Vent's scale (like the original). */
    private static final double LARGE_SIGMA = SIGMA * 15.625;

    private record Candidate(Supplier<? extends Item> egg, int mean, int preferred) {}

    // Vent roster.
    private static final List<Candidate> SHIPS = List.of(
            new Candidate(ModItems.DESTROYER_I_SPAWN_EGG, 64, -1),
            new Candidate(ModItems.DESTROYER_RO_SPAWN_EGG, 80, GRUDGE),
            new Candidate(ModItems.DESTROYER_HA_SPAWN_EGG, 100, GRUDGE),
            new Candidate(ModItems.DESTROYER_NI_SPAWN_EGG, 120, GRUDGE),
            new Candidate(ModItems.AKATSUKI_SPAWN_EGG, 150, AMMO),
            new Candidate(ModItems.HIBIKI_SPAWN_EGG, 160, ABYSSIUM),
            new Candidate(ModItems.IKAZUCHI_SPAWN_EGG, 170, AMMO),
            new Candidate(ModItems.INAZUMA_SPAWN_EGG, 170, POLYMETAL),
            new Candidate(ModItems.SUBMARINE_KA_SPAWN_EGG, 140, GRUDGE),
            new Candidate(ModItems.SUBMARINE_RO500_SPAWN_EGG, 190, ABYSSIUM));
    // Large Shipyard roster (battleships and up).
    private static final List<Candidate> LARGE_SHIPS = List.of(
            new Candidate(ModItems.KONGOU_SPAWN_EGG, 1200, AMMO),
            new Candidate(ModItems.KIRISHIMA_SPAWN_EGG, 1400, AMMO),
            new Candidate(ModItems.CARRIER_WO_SPAWN_EGG, 1000, POLYMETAL),
            new Candidate(ModItems.CARRIER_AKAGI_SPAWN_EGG, 1500, POLYMETAL),
            new Candidate(ModItems.CARRIER_KAGA_SPAWN_EGG, 1600, POLYMETAL));

    public static boolean canBuildLarge(int[] mats) {
        for (int m : mats) {
            if (m < LARGE_MIN || m > LARGE_MAX) {
                return false;
            }
        }
        return true;
    }

    public static int buildTicksLarge(int[] mats) {
        int total = mats[0] + mats[1] + mats[2] + mats[3];
        return Math.max(20, (int) Math.round((LARGE_BASE_TICKS + LARGE_TICKS_PER_EXTRA_MAT * (total - LARGE_MIN * 4))
                * com.deathbelow.shincolle.ShinColleConfig.get(com.deathbelow.shincolle.ShinColleConfig.BUILD_TIME)));
    }

    public static Item materialFor(int slot) {
        return switch (slot) {
            case GRUDGE -> ModItems.GRUDGE.get();
            case ABYSSIUM -> ModItems.ABYSS_METAL.get();
            case AMMO -> ModItems.AMMO.get();
            case POLYMETAL -> ModItems.POLYMETAL.get();
            default -> null;
        };
    }

    public static boolean canBuild(int[] mats) {
        for (int m : mats) {
            if (m < MIN_AMOUNT) {
                return false;
            }
        }
        return true;
    }

    public static int buildTicks(int[] mats) {
        int total = mats[0] + mats[1] + mats[2] + mats[3];
        return Math.max(20, (int) Math.round((BASE_TICKS + TICKS_PER_EXTRA_MAT * (total - MIN_AMOUNT * 4))
                * com.deathbelow.shincolle.ShinColleConfig.get(com.deathbelow.shincolle.ShinColleConfig.BUILD_TIME)));
    }

    public static ItemStack rollShip(int[] mats, RandomSource random) {
        return rollShip(mats, random, false);
    }

    public static ItemStack rollShip(int[] mats, RandomSource random, boolean large) {
        List<Candidate> list = large ? LARGE_SHIPS : SHIPS;
        double sigma = large ? LARGE_SIGMA : SIGMA;
        int total = mats[0] + mats[1] + mats[2] + mats[3];
        double[] weights = new double[list.size()];
        for (int i = 0; i < list.size(); i++) {
            Candidate c = list.get(i);
            weights[i] = weight(total, c.mean() - (c.preferred() >= 0 ? mats[c.preferred()] : 0), sigma);
        }
        return new ItemStack(list.get(pick(weights, random)).egg().get());
    }

    /**
     * Equipment roll, like the original small build: first the category (each has a typical total,
     * lowered by its preferred material), then an item of that category - more materials favour the rarer ones.
     */
    public static ItemStack rollEquipment(int[] mats, RandomSource random) {
        return rollEquipment(mats, random, false);
    }

    public static ItemStack rollEquipment(int[] mats, RandomSource random, boolean large) {
        double sigma = large ? LARGE_SIGMA : SIGMA;
        int total = mats[0] + mats[1] + mats[2] + mats[3];
        List<Equipment.Kind> kinds = new ArrayList<>();
        for (Equipment.Kind k : Equipment.Kind.values()) {
            if (k.large == large) {
                kinds.add(k);
            }
        }
        double[] kw = new double[kinds.size()];
        for (int i = 0; i < kinds.size(); i++) {
            Equipment.Kind k = kinds.get(i);
            kw[i] = weight(total, k.mean - (k.preferred >= 0 ? mats[k.preferred] : 0), sigma);
        }
        Equipment.Kind kind = kinds.get(pick(kw, random));

        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < Equipment.ALL.size(); i++) {
            if (Equipment.ALL.get(i).kind() == kind) {
                ids.add(i);
            }
        }
        double[] iw = new double[ids.size()];
        for (int i = 0; i < ids.size(); i++) {
            iw[i] = weight(total, Equipment.ALL.get(ids.get(i)).rarity(), sigma);
        }
        return new ItemStack(ModItems.EQUIPMENT.get(ids.get(pick(iw, random))).get());
    }

    private static double weight(int total, int mean, double sigma) {
        double d = (total - mean) / sigma;
        return Math.exp(-0.5 * d * d) + 0.01;
    }

    private static int pick(double[] weights, RandomSource random) {
        double sum = 0;
        for (double w : weights) {
            sum += w;
        }
        double r = random.nextDouble() * sum;
        for (int i = 0; i < weights.length; i++) {
            r -= weights[i];
            if (r <= 0) {
                return i;
            }
        }
        return weights.length - 1;
    }

    private ShipyardRecipes() {}
}
