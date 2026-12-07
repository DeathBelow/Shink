package com.deathbelow.shincolle.entity;

import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.world.entity.player.Player;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;

/** Ship AI goals that read the per-ship settings from the ship screen. */
public final class ShipGoals {

    /** Follow the owner using the ship's Follow Min / Max distances; teleports when far, like vanilla pets. */
    /**
     * Following and fleet orders: she keeps to her station (stationPoint): near you, at her guard point,
     * or at her place in the formation. Not in formation, she follows loosely (between follow min and max);
     * in formation she holds her place. Teleports to you only when following and far behind.
     */
    public static class Follow extends Goal {
        private final ShipEntity ship;
        private int recalc;

        public Follow(ShipEntity ship) {
            this.ship = ship;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private double distSqr() {
            net.minecraft.world.phys.Vec3 p = ship.stationPoint();
            return p == null ? -1 : ship.distanceToSqr(p);
        }

        @Override
        public boolean canUse() {
            LivingEntity o = ship.getOwner();
            if (o == null || o.isSpectator() || ship.isOrderedToSit() || ship.unableToMoveToOwner() || ship.hasSite()) {
                return false; // at work: the work area keeps her
            }
            double d = distSqr();
            if (d < 0) {
                return false;
            }
            if (ship.inFormation()) {
                return d > 2.0 * 2.0;
            }
            if (ship.followsLeader()) {
                return d > 4.0 * 4.0; // close behind the fleet's leader
            }
            double max = ship.getFollowMax();
            return d > max * max;
        }

        @Override
        public boolean canContinueToUse() {
            if (ship.isOrderedToSit() || ship.getOwner() == null || ship.hasSite()) {
                return false;
            }
            double d = distSqr();
            if (d < 0) {
                return false;
            }
            if (ship.inFormation()) {
                return d > 0.8 * 0.8;
            }
            if (ship.followsLeader()) {
                return d > 2.5 * 2.5;
            }
            double min = ship.getFollowMin();
            return d > min * min && !ship.getNavigation().isDone();
        }

        @Override
        public void start() {
            recalc = 0;
        }

        @Override
        public void stop() {
            ship.getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity owner = ship.getOwner();
            if (owner != null && ship.getGuardPos() == null) {
                ship.getLookControl().setLookAt(owner, 10.0F, ship.getMaxHeadXRot());
            }
            if (--recalc <= 0) {
                recalc = adjustedTickDelay(10);
                net.minecraft.world.phys.Vec3 p = ship.stationPoint();
                if (p == null) {
                    return;
                }
                boolean farFromOwner = owner != null && ship.distanceToSqr(owner) > (ship.inFormation() ? 32 * 32 : 12 * 12);
                if (ship.getGuardPos() == null && farFromOwner && ship.shouldTryTeleportToOwner()) {
                    ship.tryToTeleportToOwner();
                } else {
                    ship.getNavigation().moveTo(p.x, p.y, p.z, 1.1);
                }
            }
        }
    }

    /** Below the Flee HP% setting: break off and retreat to the owner. */
    /** While a player has her screen open she stops where she is and looks at them. */
    public static class HoldForViewer extends Goal {
        private final ShipEntity ship;

        public HoldForViewer(ShipEntity ship) {
            this.ship = ship;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            // A sitting ship already stays put; taking over her MOVE flag would make her stand up.
            return ship.getViewer() != null && !ship.isOrderedToSit();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            ship.getNavigation().stop();
        }

        @Override
        public void tick() {
            Player p = ship.getViewer();
            if (p != null) {
                ship.getNavigation().stop();
                ship.getLookControl().setLookAt(p, 30.0F, 30.0F);
            }
        }
    }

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
     * Movement: out of range or out of sight she closes in. In range: if the target is closing in or too close,
     * she backs off to about 60% of her range while firing; against things that shoot back she keeps moving
     * sideways around them; otherwise, at a safe distance, she holds still and fires.
     * A sitting ship uses the turret version: she stays put and fires at whatever is in range.
     */
    public static class RangedAttack extends Goal {
        private final ShipEntity ship;
        private final boolean turret;
        private LivingEntity target;
        private int lightCooldown, heavyCooldown;
        private int seeTime, repath;
        private int strafeDir = 1;
        private net.minecraft.world.phys.Vec3 lastTargetPos;
        private boolean approaching, retreating;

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
            lastTargetPos = null;
            approaching = false;
            retreating = false;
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
            // Is the target itself closing in? Judged from the target's own movement over half a second,
            // so her own moves (or you leading her) don't count.
            if (ship.tickCount % 10 == 0) {
                if (lastTargetPos != null) {
                    net.minecraft.world.phys.Vec3 moved = target.position().subtract(lastTargetPos);
                    net.minecraft.world.phys.Vec3 toShip = ship.position().subtract(target.position()).normalize();
                    approaching = moved.x * toShip.x + moved.z * toShip.z > 0.6;
                }
                lastTargetPos = target.position();
            }
            if (--repath > 0 && !ship.getNavigation().isDone()) {
                return;
            }
            repath = 10;
            if (!engaged) {
                ship.getNavigation().moveTo(target, 1.0);
                return;
            }
            double preferred = net.minecraft.util.Mth.clamp(range * 0.6, 3.0, range - 1.5);
            // Start backing off when it's too close or coming at her; once backing off, keep going until
            // she is at her preferred distance again (no flip-flopping at the edge).
            if (dist < preferred * 0.6 || (approaching && dist < preferred * 1.1)) {
                retreating = true;
            } else if (dist >= preferred) {
                retreating = false;
            }
            if (retreating) {
                if (moveAround(dist, preferred + 2.0, 0.0, 1.15)) {
                    return;
                }
                strafe(dist, preferred); // can't back up (wall, shore): slip sideways instead
                return;
            }
            if (shootsBack()) {
                strafe(dist, preferred); // keep moving against things that fire back
                return;
            }
            ship.getNavigation().stop(); // safe distance, target can't reach her: hold still and fire
        }

        private void strafe(double dist, double preferred) {
            if (ship.getRandom().nextInt(3) == 0) {
                strafeDir = -strafeDir;
            }
            repath = 15 + ship.getRandom().nextInt(15);
            if (!moveAround(dist, dist + (preferred - dist) * 0.6, strafeDir * 0.45, 1.0)) {
                strafeDir = -strafeDir;
                repath = 5;
            }
        }

        /** Move to a point at the given radius around the target, turned by angle (radians) from her current bearing. */
        private boolean moveAround(double dist, double radius, double turn, double speed) {
            double angle = Math.atan2(ship.getZ() - target.getZ(), ship.getX() - target.getX()) + turn;
            double x = target.getX() + Math.cos(angle) * radius;
            double z = target.getZ() + Math.sin(angle) * radius;
            return ship.getNavigation().moveTo(x, ship.getY(), z, speed);
        }

        /** Targets that can hit her from range: ships, skeletons/blazes/witches etc., players holding a bow or crossbow. */
        private boolean shootsBack() {
            if (target instanceof ShipEntity || target instanceof net.minecraft.world.entity.monster.RangedAttackMob) {
                return true;
            }
            return target instanceof net.minecraft.world.entity.player.Player p
                    && (p.getMainHandItem().getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem
                    || p.getOffhandItem().getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem);
        }
    }

    /**
     * Fight what the owner fights: whatever hurt the owner, and whatever the owner hits.
     * Unlike vanilla's pet goals this also works while she sits (with "Sit & fire" on).
     */
    public static class OwnerAssist extends Goal {
        private final ShipEntity ship;
        private int lastHurtBy, lastHurt;
        private LivingEntity pick;

        public OwnerAssist(ShipEntity ship) {
            this.ship = ship;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            LivingEntity owner = ship.getOwner();
            if (owner == null || !ship.isTame() || ship.isPassive() || (ship.isOrderedToSit() && !ship.isTurretMode())) {
                return false;
            }
            LivingEntity a = owner.getLastHurtByMob();
            if (a != null && owner.getLastHurtByMobTimestamp() != lastHurtBy && valid(a)) {
                lastHurtBy = owner.getLastHurtByMobTimestamp();
                pick = a;
                return true;
            }
            LivingEntity b = owner.getLastHurtMob();
            if (b != null && owner.getLastHurtMobTimestamp() != lastHurt && valid(b)) {
                lastHurt = owner.getLastHurtMobTimestamp();
                pick = b;
                return true;
            }
            return false;
        }

        private boolean valid(LivingEntity e) {
            return e.isAlive() && !ship.isFriendlyTo(e) && ship.distanceToSqr(e) < 48 * 48;
        }

        @Override
        public void start() {
            ship.setTarget(pick);
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }
    }

    private ShipGoals() {}

    /**
     * Small talk: now and then an idle ship walks over to a crewmate (or turns to you) and "says" something with an
     * emote and a voice line; the other one turns to her and answers a moment later. Ships that sit just turn their
     * heads. Nobody chats while fighting, working, walking a route or with her screen open.
     */
    public static class SmallTalk extends Goal {
        private static final int REPLY_AT = 65, SECOND_AT = 130, END_AT = 170;
        private final ShipEntity ship;
        private ShipEntity partner;
        private Player listener;
        private boolean speaker, secondLine;
        private int t;
        private net.minecraft.core.particles.SimpleParticleType[] topic;

        public SmallTalk(ShipEntity ship) {
            this.ship = ship;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        static boolean idle(ShipEntity s) {
            return s.isAlive() && s.isTame() && s.hasFuel() && s.getTarget() == null && s.getViewer() == null
                    && SiteWork.stateKind(s.getTaskState()) != 1
                    && s.chatPartner == null && !s.followsLeader();
        }

        @Override
        public boolean canUse() {
            if (ship.level().isClientSide()) {
                return false;
            }
            if (ship.chatPartner != null) { // someone started talking to her
                if (ship.tickCount - ship.chatSince > END_AT + 120) {
                    ship.chatPartner = null; // the other one never got going
                    return false;
                }
                partner = ship.chatPartner;
                speaker = false;
                return true;
            }
            if (ship.tickCount < ship.nextTalk || !idle(ship) || !ship.getNavigation().isDone()) {
                return false;
            }
            ship.nextTalk = ship.tickCount + 600 + ship.getRandom().nextInt(1200);
            List<ShipEntity> mates = ship.level().getEntitiesOfClass(ShipEntity.class, ship.getBoundingBox().inflate(8),
                    s -> s != ship && idle(s) && s.getOwnerReference() != null && ship.getOwnerReference() != null
                            && s.getOwnerReference().getUUID().equals(ship.getOwnerReference().getUUID()));
            if (!mates.isEmpty()) {
                partner = mates.get(ship.getRandom().nextInt(mates.size()));
                partner.chatPartner = ship;
                partner.chatSince = partner.tickCount;
                partner.nextTalk = partner.tickCount + 400;
                speaker = true;
                topic = pickTopic();
                return true;
            }
            LivingEntity owner = ship.getOwner();
            if (owner instanceof Player p && ship.distanceToSqr(p) < 7 * 7 && ship.getRandom().nextInt(2) == 0) {
                listener = p;
                speaker = true;
                topic = pickTopic();
                return true;
            }
            return false;
        }

        /** What she brings up, and how the other one reacts. */
        private net.minecraft.core.particles.SimpleParticleType[] pickTopic() {
            var P = com.deathbelow.shincolle.ModParticles.class;
            int mood = ship.getMoraleLevel();
            java.util.List<net.minecraft.core.particles.SimpleParticleType[]> t = new java.util.ArrayList<>();
            if (ship.getHealth() < ship.getMaxHealth() * 0.5F) {
                t.add(new net.minecraft.core.particles.SimpleParticleType[] {com.deathbelow.shincolle.ModParticles.CRY.get(), com.deathbelow.shincolle.ModParticles.SWEAT.get()});
            }
            if (mood <= 1) {
                t.add(new net.minecraft.core.particles.SimpleParticleType[] {com.deathbelow.shincolle.ModParticles.ANGER.get(), com.deathbelow.shincolle.ModParticles.SWEAT.get()});
                t.add(new net.minecraft.core.particles.SimpleParticleType[] {com.deathbelow.shincolle.ModParticles.DOTS.get(), com.deathbelow.shincolle.ModParticles.QUESTION.get()});
            } else {
                t.add(new net.minecraft.core.particles.SimpleParticleType[] {com.deathbelow.shincolle.ModParticles.NOTE.get(), com.deathbelow.shincolle.ModParticles.NOTE.get()});
                t.add(new net.minecraft.core.particles.SimpleParticleType[] {com.deathbelow.shincolle.ModParticles.QUESTION.get(), com.deathbelow.shincolle.ModParticles.EXCLAIM.get()});
                t.add(new net.minecraft.core.particles.SimpleParticleType[] {com.deathbelow.shincolle.ModParticles.EXCLAIM.get(), com.deathbelow.shincolle.ModParticles.NOTE.get()});
            }
            if (ship.getAffection() >= 50 || mood >= 3) {
                t.add(new net.minecraft.core.particles.SimpleParticleType[] {com.deathbelow.shincolle.ModParticles.HEART.get(), com.deathbelow.shincolle.ModParticles.HEART.get()});
            }
            return t.get(ship.getRandom().nextInt(t.size()));
        }

        @Override
        public boolean canContinueToUse() {
            if (t > END_AT || ship.getTarget() != null || ship.getViewer() != null) {
                return false;
            }
            if (listener != null) {
                return listener.isAlive() && ship.distanceToSqr(listener) < 12 * 12;
            }
            return partner != null && partner.isAlive() && ship.distanceToSqr(partner) < 12 * 12
                    && (speaker ? partner.chatPartner == ship
                            : ship.chatPartner == partner && ship.tickCount - ship.chatSince <= END_AT + 120);
        }

        @Override
        public void start() {
            t = 0;
            secondLine = ship.getRandom().nextInt(2) == 0;
        }

        @Override
        public void stop() {
            if (speaker && partner != null && partner.chatPartner == ship) {
                partner.chatPartner = null;
            }
            if (!speaker) {
                ship.chatPartner = null;
            }
            partner = null;
            listener = null;
            ship.getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity other = listener != null ? listener : partner;
            if (other == null) {
                return;
            }
            ship.getLookControl().setLookAt(other, 30.0F, 30.0F);
            if (!speaker) {
                return; // she listens; the speaker's goal makes her answer (see reply)
            }
            double d = ship.distanceToSqr(other);
            boolean canWalk = !ship.isOrderedToSit() && ship.getGuardPos() == null;
            if (t == 0 && canWalk && d > 3.0 * 3.0) {
                // walk over first (up to 3 seconds)
                if (ship.tickCount % 10 == 0) {
                    ship.getNavigation().moveTo(other, 0.9);
                }
                if (d > 3.0 * 3.0 && ship.getNavigation().isInProgress()) {
                    return;
                }
            }
            if (t == 0) {
                ship.getNavigation().stop();
            }
            t++;
            if (t == 1) {
                say(ship, topic[0]);
            } else if (t == REPLY_AT && partner != null) {
                say(partner, topic[1]);
            } else if (t == SECOND_AT && secondLine) {
                ship.emote(() -> topic[1], true);
            }
        }

        private static void say(ShipEntity s, net.minecraft.core.particles.SimpleParticleType emote) {
            s.emote(() -> emote, true);
            if (s.stats().voiced()) {
                s.voice(com.deathbelow.shincolle.ModSounds.IDLE.get(), 0.7F, 0.95F + s.getRandom().nextFloat() * 0.15F);
            }
        }
    }
}
