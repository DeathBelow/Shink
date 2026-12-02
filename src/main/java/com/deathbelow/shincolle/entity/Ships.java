package com.deathbelow.shincolle.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** The individual ships. Each one is just its stats for now; special abilities come later. */
public final class Ships {

    public static class Akatsuki extends ShipEntity {
        private static final ShipStats STATS = new ShipStats(25, 16F, false, true);

        public Akatsuki(EntityType<? extends Akatsuki> type, Level level) {
            super(type, level);
        }

        @Override
        public ShipStats stats() {
            return STATS;
        }

        @Override
        public MarriageBuff marriageBuff() {
            return new MarriageBuff(net.minecraft.world.effect.MobEffects.HASTE, true, 80, 30, 0);
        }
    }

    public static class Kongou extends ShipEntity {
        private static final ShipStats STATS = new ShipStats(50, 24F, true, true);

        public Kongou(EntityType<? extends Kongou> type, Level level) {
            super(type, level);
        }

        @Override
        public ShipStats stats() {
            return STATS;
        }

        @Override
        public MarriageBuff marriageBuff() {
            return new MarriageBuff(net.minecraft.world.effect.MobEffects.HEALTH_BOOST, false, 140, 120, 0);
        }
    }

    public static class DestroyerI extends ShipEntity {
        private static final ShipStats STATS = new ShipStats(30, 14F, false, false);

        public DestroyerI(EntityType<? extends DestroyerI> type, Level level) {
            super(type, level);
        }

        @Override
        public ShipStats stats() {
            return STATS;
        }

        @Override
        public MarriageBuff marriageBuff() {
            return new MarriageBuff(net.minecraft.world.effect.MobEffects.SPEED, true, 80, 45, 0);
        }
    }

    public static class Hibiki extends ShipEntity {
        private static final ShipStats STATS = new ShipStats(25, 16F, false, true);

        public Hibiki(EntityType<? extends Hibiki> type, Level level) {
            super(type, level);
        }

        @Override
        public ShipStats stats() {
            return STATS;
        }

        @Override
        public MarriageBuff marriageBuff() {
            return new MarriageBuff(net.minecraft.world.effect.MobEffects.JUMP_BOOST, true, 80, 45, 1);
        }
    }

    public static class Ikazuchi extends ShipEntity {
        private static final ShipStats STATS = new ShipStats(22, 16F, false, true);

        public Ikazuchi(EntityType<? extends Ikazuchi> type, Level level) {
            super(type, level);
        }

        @Override
        public ShipStats stats() {
            return STATS;
        }

        @Override
        public MarriageBuff marriageBuff() {
            return new MarriageBuff(net.minecraft.world.effect.MobEffects.STRENGTH, true, 80, 50, 0);
        }
    }

    public static class Inazuma extends ShipEntity {
        private static final ShipStats STATS = new ShipStats(22, 16F, false, true);

        public Inazuma(EntityType<? extends Inazuma> type, Level level) {
            super(type, level);
        }

        @Override
        public ShipStats stats() {
            return STATS;
        }

        @Override
        public MarriageBuff marriageBuff() {
            return new MarriageBuff(net.minecraft.world.effect.MobEffects.SPEED, true, 80, 45, 0);
        }
    }

    public static class DestroyerRo extends ShipEntity {
        private static final ShipStats STATS = new ShipStats(30, 14F, false, false);

        public DestroyerRo(EntityType<? extends DestroyerRo> type, Level level) {
            super(type, level);
        }

        @Override
        public ShipStats stats() {
            return STATS;
        }

        @Override
        public MarriageBuff marriageBuff() {
            return new MarriageBuff(net.minecraft.world.effect.MobEffects.HASTE, true, 80, 30, 0);
        }
    }

    public static class DestroyerHa extends ShipEntity {
        private static final ShipStats STATS = new ShipStats(28, 14F, false, false);

        public DestroyerHa(EntityType<? extends DestroyerHa> type, Level level) {
            super(type, level);
        }

        @Override
        public ShipStats stats() {
            return STATS;
        }

        @Override
        public MarriageBuff marriageBuff() {
            return new MarriageBuff(net.minecraft.world.effect.MobEffects.JUMP_BOOST, true, 80, 45, 1);
        }
    }

    public static class DestroyerNi extends ShipEntity {
        private static final ShipStats STATS = new ShipStats(32, 15F, false, false);

        public DestroyerNi(EntityType<? extends DestroyerNi> type, Level level) {
            super(type, level);
        }

        @Override
        public ShipStats stats() {
            return STATS;
        }

        @Override
        public MarriageBuff marriageBuff() {
            return new MarriageBuff(net.minecraft.world.effect.MobEffects.STRENGTH, true, 80, 50, 0);
        }
    }

    private Ships() {}

    /** Wo-class standard carrier (abyssal): attacks with aircraft only. */
    public static class CarrierWo extends ShipEntity {
        private static final ShipStats STATS = new ShipStats(40, 22F, false, false, true);

        public CarrierWo(EntityType<? extends CarrierWo> type, Level level) {
            super(type, level);
        }

        @Override
        public ShipStats stats() {
            return STATS;
        }

        @Override
        public MarriageBuff marriageBuff() {
            return new MarriageBuff(net.minecraft.world.effect.MobEffects.STRENGTH, false, 30, 80, 0);
        }
    }

    /** Akagi: flies Zero fighters and Type 97 torpedo bombers. */
    public static class Akagi extends ShipEntity {
        private static final ShipStats STATS = new ShipStats(40, 24F, false, true, true);

        public Akagi(EntityType<? extends Akagi> type, Level level) {
            super(type, level);
        }

        @Override
        public ShipStats stats() {
            return STATS;
        }

        @Override
        public MarriageBuff marriageBuff() {
            return new MarriageBuff(net.minecraft.world.effect.MobEffects.JUMP_BOOST, false, 50, 85, 0);
        }

        @Override
        protected EntityType<? extends Aircraft> fighterType() { return ModEntities.AIRCRAFT_ZERO.get(); }

        @Override
        protected EntityType<? extends Aircraft> bomberType() { return ModEntities.AIRCRAFT_T.get(); }
    }

    /** Kaga: like Akagi, a little tougher and slower. */
    public static class Kaga extends ShipEntity {
        private static final ShipStats STATS = new ShipStats(44, 24F, false, true, true);

        public Kaga(EntityType<? extends Kaga> type, Level level) {
            super(type, level);
        }

        @Override
        public ShipStats stats() {
            return STATS;
        }

        @Override
        public MarriageBuff marriageBuff() {
            return new MarriageBuff(net.minecraft.world.effect.MobEffects.JUMP_BOOST, false, 50, 85, 0);
        }

        @Override
        protected EntityType<? extends Aircraft> fighterType() { return ModEntities.AIRCRAFT_ZERO.get(); }

        @Override
        protected EntityType<? extends Aircraft> bomberType() { return ModEntities.AIRCRAFT_T.get(); }
    }

    /** Ka-class submarine (abyssal): torpedoes from below the surface. */
    public static class SubmarineKa extends ShipEntity {
        private static final ShipStats STATS = new ShipStats(36, 15F, false, false);

        public SubmarineKa(EntityType<? extends SubmarineKa> type, Level level) {
            super(type, level);
        }

        @Override
        public ShipStats stats() {
            return STATS;
        }

        @Override
        public MarriageBuff marriageBuff() {
            return new MarriageBuff(net.minecraft.world.effect.MobEffects.INVISIBILITY, true, 40, 0, 0);
        }

        @Override
        public boolean isSubmarine() {
            return true;
        }
    }

    /** Ro-500 (ex U-511): submarine ship girl. */
    public static class Ro500 extends ShipEntity {
        private static final ShipStats STATS = new ShipStats(34, 16F, false, true);

        public Ro500(EntityType<? extends Ro500> type, Level level) {
            super(type, level);
        }

        @Override
        public ShipStats stats() {
            return STATS;
        }

        @Override
        public MarriageBuff marriageBuff() {
            return new MarriageBuff(net.minecraft.world.effect.MobEffects.INVISIBILITY, true, 40, 0, 0);
        }

        @Override
        public boolean isSubmarine() {
            return true;
        }
    }

    /** Kirishima (Kongou class battleship). */
    public static class Kirishima extends ShipEntity {
        private static final ShipStats STATS = new ShipStats(50, 24F, true, true);

        public Kirishima(EntityType<? extends Kirishima> type, Level level) {
            super(type, level);
        }

        @Override
        public ShipStats stats() {
            return STATS;
        }

        @Override
        public MarriageBuff marriageBuff() {
            return new MarriageBuff(net.minecraft.world.effect.MobEffects.NIGHT_VISION, false, 100, 0, 0);
        }

        /** Original Kirishima: her hits can blind (chance grows with her level). */
        @Override
        protected void onHitEffects(net.minecraft.world.entity.LivingEntity victim) {
            super.onHitEffects(victim);
            if (this.getRandom().nextInt(100) < Math.min(getShipLevel(), 100)) {
                victim.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS, 50 + getShipLevel(), 0));
            }
        }
    }
}
