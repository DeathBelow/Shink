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

    private ShipGoals() {}
}
