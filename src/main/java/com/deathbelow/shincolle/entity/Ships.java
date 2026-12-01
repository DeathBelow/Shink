package com.deathbelow.shincolle.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** The individual ships. Each one is just its stats for now; special abilities come later. */
public final class Ships {

    public static class Akatsuki extends ShipEntity {
        public Akatsuki(EntityType<? extends Akatsuki> type, Level level) {
            super(type, level, new ShipStats(25, 16F, false, true));
        }
    }

    public static class Kongou extends ShipEntity {
        public Kongou(EntityType<? extends Kongou> type, Level level) {
            super(type, level, new ShipStats(50, 24F, true, true));
        }
    }

    public static class DestroyerI extends ShipEntity {
        public DestroyerI(EntityType<? extends DestroyerI> type, Level level) {
            super(type, level, new ShipStats(30, 14F, false, false));
        }
    }

    private Ships() {}
}
