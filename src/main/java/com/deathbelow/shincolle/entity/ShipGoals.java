package com.deathbelow.shincolle.entity;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;

/** Ship AI goals that read the per-ship settings from the ship screen. */
public final class ShipGoals {

    /** Follow the owner using the ship's Follow Min / Max distances; teleports when far, like vanilla pets. */
    public static class Follow extends Goal {
        private final ShipEntity ship;
        private LivingEntity owner;
        private int recalc;

        public Follow(ShipEntity ship) {
            this.ship = ship;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity o = ship.getOwner();
            if (o == null || o.isSpectator() || ship.isOrderedToSit() || ship.unableToMoveToOwner()) {
                return false;
            }
            double max = ship.getFollowMax();
            if (ship.distanceToSqr(o) < max * max) {
                return false;
            }
            owner = o;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            if (owner == null || ship.isOrderedToSit() || ship.getNavigation().isDone()) {
                return false;
            }
            double min = ship.getFollowMin();
            return ship.distanceToSqr(owner) > min * min;
        }

        @Override
        public void start() {
            recalc = 0;
        }

        @Override
        public void stop() {
            owner = null;
            ship.getNavigation().stop();
        }

        @Override
        public void tick() {
            ship.getLookControl().setLookAt(owner, 10.0F, ship.getMaxHeadXRot());
            if (--recalc <= 0) {
                recalc = adjustedTickDelay(10);
                if (ship.shouldTryTeleportToOwner()) {
                    ship.tryToTeleportToOwner();
                } else {
                    ship.getNavigation().moveTo(owner, 1.1);
                }
            }
        }
    }

    /** Below the Flee HP% setting: break off and retreat to the owner. */
    public static class Flee extends Goal {
        private final ShipEntity ship;
        private int recalc;

        public Flee(ShipEntity ship) {
            this.ship = ship;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return ship.isFleeing() && ship.getOwner() != null && !ship.isOrderedToSit();
        }

        @Override
        public void start() {
            recalc = 0;
            ship.setTarget(null);
        }

        @Override
        public void tick() {
            LivingEntity owner = ship.getOwner();
            if (owner != null && --recalc <= 0) {
                recalc = adjustedTickDelay(10);
                if (ship.distanceToSqr(owner) > 9.0) {
                    ship.getNavigation().moveTo(owner, 1.3);
                }
            }
        }
    }

    /** "Pick up items": walk to nearby drops when idle; collecting happens in ShipEntity#tick. */
    public static class Pickup extends Goal {
        private final ShipEntity ship;
        private ItemEntity item;

        public Pickup(ShipEntity ship) {
            this.ship = ship;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!ship.isPickupEnabled() || !ship.isTame() || ship.isOrderedToSit() || ship.getTarget() != null
                    || ship.getRandom().nextInt(10) != 0) {
                return false;
            }
            LivingEntity owner = ship.getOwner();
            if (owner != null && ship.distanceToSqr(owner) > Math.pow(ship.getFollowMax() + 4, 2)) {
                return false;
            }
            List<ItemEntity> items = ship.level().getEntitiesOfClass(ItemEntity.class, ship.getBoundingBox().inflate(8.0),
                    e -> e.isAlive() && !e.hasPickUpDelay() && ship.getCargo().canAddItem(e.getItem()));
            item = items.stream().min(Comparator.comparingDouble(ship::distanceToSqr)).orElse(null);
            return item != null;
        }

        @Override
        public boolean canContinueToUse() {
            return item != null && item.isAlive() && ship.getTarget() == null && !ship.getNavigation().isDone();
        }

        @Override
        public void start() {
            ship.getNavigation().moveTo(item, 1.0);
        }

        @Override
        public void stop() {
            item = null;
        }
    }

    /**
     * Gunfire with two independent guns: light (instant hits, ammo) and heavy (arcing shells, heavy ammo),
     * each on its own reload. Intervals and range are read every time, so equipment changes apply at once.
     * Movement: out of range or out of sight she closes in; in range she keeps a preferred distance
     * (about 60% of her range), backs off when something gets too close, and circles the target
     * instead of standing still, switching direction now and then.
     * A sitting ship uses the turret version: she stays put and fires at whatever is in range.
     */
    public static class RangedAttack extends Goal {
        private final ShipEntity ship;
        private final boolean turret;
        private LivingEntity target;
        private int lightCooldown, heavyCooldown;
        private int seeTime, repath;
        private int strafeDir = 1;

        public RangedAttack(ShipEntity ship, boolean turret) {
            this.ship = ship;
            this.turret = turret;
            setFlags(turret ? EnumSet.of(Flag.LOOK) : EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = ship.getTarget();
            if (t == null || !t.isAlive() || ship.isOrderedToSit() != turret || (turret && !ship.isTurretMode())) {
                return false;
            }
            target = t;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            // A short aim before the first shots; the heavy guns a bit longer.
            lightCooldown = Math.max(lightCooldown, 10);
            heavyCooldown = Math.max(heavyCooldown, 20);
            repath = 0;
        }

        @Override
        public void stop() {
            target = null;
            seeTime = 0;
            if (!turret) {
                ship.getNavigation().stop();
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            lightCooldown--;
            heavyCooldown--;
            if (target == null) {
                return;
            }
            float range = ship.getAttackRange();
            double distSqr = ship.distanceToSqr(target.getX(), target.getY(), target.getZ());
            boolean canSee = ship.getSensing().hasLineOfSight(target);
            seeTime = canSee ? seeTime + 1 : 0;
            boolean inRange = distSqr <= range * range;
            ship.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (!turret) {
                move(range, Math.sqrt(distSqr), canSee && inRange);
            }
            if (!canSee || !inRange || seeTime < 5) {
                return;
            }
            if (lightCooldown <= 0 && ship.canUseLight()) {
                float power = net.minecraft.util.Mth.clamp((float) Math.sqrt(distSqr) / range, 0.1F, 1.0F);
                ship.performRangedAttack(target, power);
                lightCooldown = ship.getAttackInterval();
            }
            if (heavyCooldown <= 0 && ship.canUseHeavy()) {
                ship.performHeavyAttack(target);
                heavyCooldown = ship.getHeavyAttackInterval();
            }
        }

        private void move(float range, double dist, boolean engaged) {
            if (--repath > 0 && !ship.getNavigation().isDone()) {
                return;
            }
            repath = 15 + ship.getRandom().nextInt(15);
            if (!engaged) {
                ship.getNavigation().moveTo(target, 1.0);
                return;
            }
            double preferred = net.minecraft.util.Mth.clamp(range * 0.6, 3.0, range - 1.5);
            if (ship.getRandom().nextInt(4) == 0) {
                strafeDir = -strafeDir;
            }
            // Next point on a circle around the target, a little further round, drifting to the preferred distance.
            double angle = Math.atan2(ship.getZ() - target.getZ(), ship.getX() - target.getX()) + strafeDir * 0.45;
            double radius = dist < range * 0.35 ? preferred : dist + (preferred - dist) * 0.6;
            double x = target.getX() + Math.cos(angle) * radius;
            double z = target.getZ() + Math.sin(angle) * radius;
            if (!ship.getNavigation().moveTo(x, ship.getY(), z, 1.0)) {
                strafeDir = -strafeDir; // blocked that way: try the other side next time
                repath = 5;
            }
        }
    }

    private ShipGoals() {}
}
