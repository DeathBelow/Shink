package com.deathbelow.shincolle.entity;

import com.deathbelow.shincolle.ModSounds;
import java.util.Map;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * A ship's light-gun shot: a fast, straight tracer. It hits the first thing in its path — a block, or any
 * entity that isn't on the shooter's side — so mobs standing in the way take the hit, and a missed shot
 * (rolled from the ship's accuracy) really flies past and can hit whatever is behind.
 */
public class LightShell extends Projectile {
    private static final EntityDataAccessor<Vector3fc> DATA_START = SynchedEntityData.defineId(LightShell.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3fc> DATA_VEL = SynchedEntityData.defineId(LightShell.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> DATA_HEAVY_GUN = SynchedEntityData.defineId(LightShell.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions TRACER = new DustParticleOptions(0xFFB040, 0.7F);
    public static final double SPEED = 1.6;

    private float damage;
    private int life = 40;
    private int age;
    private Map<LivingEntity, Float> salvo;

    public LightShell(EntityType<? extends LightShell> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_START, new Vector3f());
        builder.define(DATA_VEL, new Vector3f());
        builder.define(DATA_HEAVY_GUN, false);
    }

    public void setSalvo(Map<LivingEntity, Float> salvo) {
        this.salvo = salvo;
    }

    /**
     * Fire at the target's predicted position. On a miss the aim point is pushed 1-2 blocks off the target, so
     * the shell goes past it.
     */
    public void fireAt(LivingEntity target, float damage, boolean hit, boolean heavyGun, double spread) {
        this.damage = damage;
        Vec3 from = this.position();
        Vec3 aim = new Vec3(target.getX(), target.getY(0.55), target.getZ());
        int t = (int) Math.ceil(aim.distanceTo(from) / SPEED);
        Vec3 move = target.getDeltaMovement();
        aim = aim.add(move.x * t, target instanceof Aircraft ? move.y * t : 0, move.z * t); // planes: lead in 3D
        Vec3 dir = aim.subtract(from);
        Vec3 side = new Vec3(-dir.z, 0, dir.x).normalize();
        if (!hit) {
            double off = (1.0 + this.random.nextDouble()) * (this.random.nextBoolean() ? 1 : -1);
            aim = aim.add(side.scale(off)).add(0, (this.random.nextDouble() - 0.3) * 1.2, 0);
        }
        aim = aim.add(side.scale(spread));
        Vec3 vel = aim.subtract(from).normalize().scale(SPEED);
        this.life = (int) Math.ceil(aim.distanceTo(from) / SPEED) + 12; // carries on a little past the target
        this.entityData.set(DATA_HEAVY_GUN, heavyGun);
        this.entityData.set(DATA_START, new Vector3f((float) from.x, (float) from.y, (float) from.z));
        this.entityData.set(DATA_VEL, new Vector3f((float) vel.x, (float) vel.y, (float) vel.z));
        this.setYRot((float) (Math.atan2(vel.x, vel.z) * 180 / Math.PI));
    }

    private Vec3 positionAt(int n) {
        Vector3fc s = this.entityData.get(DATA_START);
        Vector3fc v = this.entityData.get(DATA_VEL);
        return new Vec3(s.x() + v.x() * n, s.y() + v.y() * n, s.z() + v.z() * n);
    }

    @Override
    public void tick() {
        this.setDeltaMovement(Vec3.ZERO);
        super.tick();
        if (this.isRemoved()) {
            return;
        }
        Vec3 now = this.position();
        Vec3 next = positionAt(++age);
        this.setDeltaMovement(next.subtract(now));
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        this.setDeltaMovement(Vec3.ZERO);
        if (this.level().isClientSide()) {
            this.setPos(next);
            boolean big = this.entityData.get(DATA_HEAVY_GUN);
            for (int i = 0; i < 3; i++) {
                Vec3 p = now.lerp(next, i / 3.0);
                this.level().addParticle(TRACER, p.x, p.y, p.z, 0, 0, 0);
            }
            if (big) {
                this.level().addParticle(ParticleTypes.SMOKE, now.x, now.y, now.z, 0, 0, 0);
            }
            return;
        }
        if (hit.getType() != HitResult.Type.MISS) {
            this.setPos(hit.getLocation());
            impact(hit);
            return;
        }
        this.setPos(next);
        // Shots stop at the water surface, except from submarines and ships with anti-sub gear (they hit submerged targets).
        boolean underwaterShot = this.getOwner() instanceof ShipEntity s && (s.isSubmarine() || s.equipStats().antiSub() > 0);
        if (age > life || (this.isInWater() && !underwaterShot)) {
            if (this.isInWater() && this.level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.3, getZ(), 10, 0.2, 0.1, 0.2, 0.1);
            }
            this.discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        if (!super.canHitEntity(e) || e instanceof Projectile) {
            return false;
        }
        return !(this.getOwner() instanceof ShipEntity ship) || !ship.isFriendlyTo(e);
    }

    private void impact(HitResult hit) {
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        if (hit instanceof EntityHitResult eh && eh.getEntity() instanceof LivingEntity e && this.getOwner() instanceof ShipEntity ship) {
            float dmg = damage + ship.specialDamageAgainst(e);
            boolean crit = ship.getRandom().nextFloat() < ship.getCritChance();
            if (crit) {
                dmg *= 1.5F;
                server.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY(0.5), e.getZ(), 12, 0.3, 0.3, 0.3, 0.2);
                CombatText.show(server, e, CombatText.CRIT);
            }
            float total = dmg;
            if (salvo != null) {
                Float before = salvo.get(e);
                if (before != null && e.hurtTime > 0) {
                    total = before + dmg;
                }
                salvo.put(e, total);
            }
            ship.dealDamage(server, e, this.damageSources().mobProjectile(this, ship), total);
            if (e instanceof Mob m && m.isAlive() && m.getTarget() == null && !ship.isFriendlyTo(m)) {
                m.setTarget(ship);
            }
        }
        server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        this.playSound(ModSounds.EXPLODE.get(), 0.5F, 1.1F + this.random.nextFloat() * 0.2F);
        this.discard();
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
