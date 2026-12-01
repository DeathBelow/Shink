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

    private record Candidate(Supplier<? extends Item> egg, int mean, int preferred) {}

    // Current roster. Kongou will move to the Large Shipyard once that exists.
    private static final List<Candidate> SHIPS = List.of(
            new Candidate(ModItems.DESTROYER_I_SPAWN_EGG, 64, -1),
            new Candidate(ModItems.AKATSUKI_SPAWN_EGG, 150, AMMO),
            new Candidate(ModItems.KONGOU_SPAWN_EGG, 280, ABYSSIUM));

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
        return BASE_TICKS + TICKS_PER_EXTRA_MAT * (total - MIN_AMOUNT * 4);
    }

    public static ItemStack rollShip(int[] mats, RandomSource random) {
        int total = mats[0] + mats[1] + mats[2] + mats[3];
        double[] weights = new double[SHIPS.size()];
        double sum = 0;
        for (int i = 0; i < SHIPS.size(); i++) {
            Candidate c = SHIPS.get(i);
            int mean = c.mean() - (c.preferred() >= 0 ? mats[c.preferred()] : 0);
            double d = (total - mean) / SIGMA;
            weights[i] = Math.exp(-0.5 * d * d) + 0.01;
            sum += weights[i];
        }
        double r = random.nextDouble() * sum;
        for (int i = 0; i < SHIPS.size(); i++) {
            r -= weights[i];
            if (r <= 0) {
                return new ItemStack(SHIPS.get(i).egg().get());
            }
        }
        return new ItemStack(SHIPS.get(0).egg().get());
    }

    /**
     * Equipment roll, like the original small build: first the category (each has a typical total,
     * lowered by its preferred material), then an item of that category - more materials favour the rarer ones.
     */
    public static ItemStack rollEquipment(int[] mats, RandomSource random) {
        int total = mats[0] + mats[1] + mats[2] + mats[3];
        Equipment.Kind[] kinds = Equipment.Kind.values();
        double[] kw = new double[kinds.length];
        for (int i = 0; i < kinds.length; i++) {
            Equipment.Kind k = kinds[i];
            kw[i] = weight(total, k.mean - (k.preferred >= 0 ? mats[k.preferred] : 0));
        }
        Equipment.Kind kind = kinds[pick(kw, random)];

        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < Equipment.ALL.size(); i++) {
            if (Equipment.ALL.get(i).kind() == kind) {
                ids.add(i);
            }
        }
        double[] iw = new double[ids.size()];
        for (int i = 0; i < ids.size(); i++) {
            iw[i] = weight(total, Equipment.ALL.get(ids.get(i)).rarity());
        }
        return new ItemStack(ModItems.EQUIPMENT.get(ids.get(pick(iw, random))).get());
    }

    private static double weight(int total, int mean) {
        double d = (total - mean) / SIGMA;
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
