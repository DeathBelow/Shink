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
    }

    private Ships() {}
}
