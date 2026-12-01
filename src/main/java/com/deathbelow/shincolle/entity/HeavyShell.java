package com.deathbelow.shincolle.entity;

import com.deathbelow.shincolle.ModItems;
import com.deathbelow.shincolle.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A ship's heavy attack (the original "abyss missile"): flies in an arc to where the target will be,
 * then bursts, damaging every enemy within {@link #RADIUS} blocks. Never hurts the shooter's own side.
 */
public class HeavyShell extends Projectile implements ItemSupplier {
    private static final EntityDataAccessor<Float> DATA_GRAVITY = SynchedEntityData.defineId(HeavyShell.class, EntityDataSerializers.FLOAT);
    public static final double RADIUS = 3.5;
    private static final double SPEED = 0.7;  // blocks per tick, horizontally
    private static final int MAX_LIFE = 200;

    private float damage;
    private int flightTicks = MAX_LIFE;
    private Entity mainTarget;
    private int age;

    public HeavyShell(EntityType<? extends HeavyShell> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_GRAVITY, 0.0F);
    }

    /** Aim at the target's predicted position; the arc rises about a quarter of the distance. */
    public void launchAt(LivingEntity target, float damage) {
        this.damage = damage;
        this.mainTarget = target;
        Vec3 from = this.position();
        Vec3 aim = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.2, target.getZ());
        double dxz = Math.sqrt(sq(aim.x - from.x) + sq(aim.z - from.z));
        int t = Math.max(1, (int) Math.ceil(dxz / SPEED));
        // Lead the target by its current movement.
        Vec3 move = target.getDeltaMovement();
        aim = aim.add(move.x * t, 0, move.z * t);
        dxz = Math.sqrt(sq(aim.x - from.x) + sq(aim.z - from.z));
        Vec3 d = aim.subtract(from);
        if (dxz <= 4.0) {
            // Close: straight shot.
            this.setDeltaMovement(d.normalize().scale(SPEED));
            this.flightTicks = (int) Math.ceil(d.length() / SPEED) + 2;
            return;
        }
        t = Math.max(1, (int) Math.ceil(dxz / SPEED));
        double apex = d.length() * 0.25;
        double g = 8.0 * apex / ((double) t * t);
        // Gravity is applied before each move: y(t) = t*vy - g*t(t+1)/2.
        double vy = d.y / t + g * (t + 1) / 2.0;
        this.entityData.set(DATA_GRAVITY, (float) g);
        this.setDeltaMovement(d.x / t, vy, d.z / t);
        this.flightTicks = t + 1;
    }

    private static double sq(double v) {
        return v * v;
    }

    /**
     * Own flight physics (no drag, our own gravity), the same on server and client, so the arc you see
     * is the arc that lands: each tick gravity is applied, then the shell moves by its velocity.
     */
    @Override
    public void tick() {
        super.tick();
        if (this.isRemoved()) {
            return;
        }
        age++;
        Vec3 vel = this.getDeltaMovement().add(0.0, -this.entityData.get(DATA_GRAVITY), 0.0);
        this.setDeltaMovement(vel);
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS) {
            this.setPos(hit.getLocation());
            if (!this.level().isClientSide()) {
                burst();
            }
            return;
        }
        this.setPos(this.position().add(vel));
        this.updateRotation();
        if (this.level().isClientSide()) {
            this.level().addParticle(ParticleTypes.CLOUD, this.getX(), this.getY(), this.getZ(), 0.0, 0.0, 0.0);
            return;
        }
        // Reached the aim point (targets on the water have no block to hit), fell into the sea, or flew too long.
        if (age >= flightTicks || this.isInWater() || age > MAX_LIFE) {
            burst();
        }
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        if (!super.canHitEntity(e)) {
            return false;
        }
        return !(this.getOwner() instanceof ShipEntity ship) || !ship.isFriendlyTo(e);
    }

    private void burst() {
        if (!(this.level() instanceof ServerLevel server) || this.isRemoved()) {
            return;
        }
        if (this.getOwner() instanceof ShipEntity ship) {
            for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(RADIUS),
                    e -> e.isAlive() && isEnemy(ship, e))) {
                float dmg = damage + ship.specialDamageAgainst(e);
                if (ship.getRandom().nextFloat() < ship.getCritChance()) {
                    dmg *= 1.5F;
                    server.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY(0.5), e.getZ(), 12, 0.3, 0.3, 0.3, 0.2);
                }
                e.hurtServer(server, this.damageSources().explosion(this, ship), dmg);
            }
        }
        server.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY(), this.getZ(), 3, 0.6, 0.4, 0.6, 0.0);
        server.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY(), this.getZ(), 8, 0.5, 0.3, 0.5, 0.03);
        this.playSound(ModSounds.EXPLODE.get(), 1.0F, 0.8F + this.random.nextFloat() * 0.3F);
        this.discard();
    }

    /** Splash only hurts the shooter's enemies: its target, monsters, and the other side's ships/players. */
    private boolean isEnemy(ShipEntity ship, LivingEntity e) {
        if (ship.isFriendlyTo(e)) {
            return false;
        }
        if (e == mainTarget || e == ship.getTarget() || e instanceof Enemy) {
            return true;
        }
        if (ship.isWild()) {
            return e instanceof Player || (e instanceof ShipEntity s && s.isTame());
        }
        return e instanceof ShipEntity s && s.isWild();
    }

    /** Not saved: a shell in flight when the world closes just disappears. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(ModItems.HEAVY_AMMO.get());
    }
}
