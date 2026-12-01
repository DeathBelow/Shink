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
     * Gunfire, like vanilla's ranged attack goal, but with two independent guns: light (instant hits, ammo)
     * and heavy (arcing shells, heavy ammo), each on its own reload. Intervals and range are read every
     * time, so equipment changes take effect at once.
     */
    public static class RangedAttack extends Goal {
        private final ShipEntity ship;
        private LivingEntity target;
        private int lightCooldown, heavyCooldown;
        private int seeTime;

        public RangedAttack(ShipEntity ship) {
            this.ship = ship;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = ship.getTarget();
            if (t == null || !t.isAlive()) {
                return false;
            }
            target = t;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() || (target != null && target.isAlive() && !ship.getNavigation().isDone());
        }

        @Override
        public void start() {
            // A short aim before the first shots; the heavy guns a bit longer.
            lightCooldown = Math.max(lightCooldown, 10);
            heavyCooldown = Math.max(heavyCooldown, 20);
        }

        @Override
        public void stop() {
            target = null;
            seeTime = 0;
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
            if (inRange && seeTime >= 5) {
                ship.getNavigation().stop();
            } else {
                ship.getNavigation().moveTo(target, 1.0);
            }
            ship.getLookControl().setLookAt(target, 30.0F, 30.0F);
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
    }

    private ShipGoals() {}
}
