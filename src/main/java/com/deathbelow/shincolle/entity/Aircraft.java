package com.deathbelow.shincolle.entity;

import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A carrier's aircraft (original EntityAirplane / Zero / T / Takoyaki). Launched at the carrier's target:
 * fighters circle it and strafe with their guns, bombers fly over it and drop one bomb. Then they fly back and
 * land on their carrier (the plane is ready again). Planes fly through blocks; they can be shot down.
 * Not saved: planes in the air when the world closes are back on their carrier.
 */
public class Aircraft extends PathfinderMob {
    private static final int MAX_LIFE = 20 * 60;

    private final boolean bomber;
    private UUID hostId;
    private ShipEntity host;
    private LivingEntity target;
    private float damage;
    private int ammo;
    private int cooldown;
    private boolean returning;
    private int life;

    public Aircraft(EntityType<? extends Aircraft> type, Level level, boolean bomber) {
        super(type, level);
        this.bomber = bomber;
        this.setNoGravity(true);
        this.noPhysics = true;
    }

    public static AttributeSupplier.Builder attributes(double hp) {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, hp)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.FOLLOW_RANGE, 48);
    }

    public boolean isBomber() {
        return bomber;
    }

    /** What this plane is attacking (null when flying home). */
    public LivingEntity getTargetEntity() {
        return returning ? null : target;
    }

    public ShipEntity getHost() {
        if (host == null && hostId != null && this.level() instanceof ServerLevel server
                && server.getEntity(hostId) instanceof ShipEntity s) {
            host = s;
        }
        return host;
    }

    /** Set up a fresh launch from the carrier. */
    public void launch(ShipEntity carrier, LivingEntity target, float damage) {
        this.host = carrier;
        this.hostId = carrier.getUUID();
        this.target = target;
        this.damage = damage;
        this.ammo = bomber ? 1 : 4;
        this.cooldown = 20;
        this.setPos(carrier.getX(), carrier.getY() + carrier.getBbHeight() * 0.9, carrier.getZ());
        Vec3 look = carrier.getLookAngle();
        this.setDeltaMovement(look.x * 0.3, 0.35, look.z * 0.3);
    }

    @Override
    protected void registerGoals() {
        // Flown by customServerAiStep.
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        ShipEntity h = getHost();
        if (h == null || !h.isAlive() || ++life > MAX_LIFE) {
            this.discard();
            return;
        }
        if (cooldown > 0) {
            cooldown--;
        }
        // Fighters intercept enemy planes near them first.
        if (!bomber && !returning && ammo > 0 && this.tickCount % 10 == 0 && !(target instanceof Aircraft a && a.isAlive())) {
            Aircraft enemy = null;
            double best = 16.0 * 16.0;
            for (Aircraft a : level.getEntitiesOfClass(Aircraft.class, this.getBoundingBox().inflate(16.0),
                    a -> a != this && a.isAlive() && a.getHost() != null && !h.isFriendlyTo(a))) {
                double d = this.distanceToSqr(a);
                if (d < best) {
                    best = d;
                    enemy = a;
                }
            }
            if (enemy != null) {
                target = enemy;
            }
        }
        if (!returning && (target == null || !target.isAlive() || h.isFriendlyTo(target))) {
            LivingEntity next = h.getTarget();
            if (next != null && next.isAlive() && !h.isFriendlyTo(next)) {
                target = next;
            } else {
                returning = true;
            }
        }
        if (!returning && ammo <= 0) {
            returning = true;
        }

        Vec3 goal;
        double speed = bomber ? 0.5 : 0.65;
        if (returning) {
            goal = new Vec3(h.getX(), h.getY() + h.getBbHeight(), h.getZ());
            if (this.position().distanceToSqr(goal) < 2.5 * 2.5) {
                h.landAircraft(bomber);
                this.discard();
                return;
            }
        } else if (bomber) {
            // Fly over the target and release when right above it.
            Vec3 lead = target.getDeltaMovement().scale(8);
            goal = new Vec3(target.getX() + lead.x, target.getY() + target.getBbHeight() + 6, target.getZ() + lead.z);
            double dx = target.getX() + lead.x - getX(), dz = target.getZ() + lead.z - getZ();
            if (dx * dx + dz * dz < 2.0 && cooldown <= 0) {
                dropBomb(level, h);
            }
        } else {
            // Circle the target and strafe it.
            double a = (life + getId() * 13) * 0.08;
            goal = new Vec3(target.getX() + Math.cos(a) * 6, target.getY() + target.getBbHeight() + 4, target.getZ() + Math.sin(a) * 6);
            if (cooldown <= 0 && this.distanceToSqr(target) < 14 * 14 && this.hasLineOfSight(target)) {
                fire(level, h);
            }
        }
        steer(goal, speed);
    }

    private void steer(Vec3 goal, double speed) {
        Vec3 want = goal.subtract(this.position());
        double d = want.length();
        if (d > 0.01) {
            want = want.scale(Math.min(speed, d) / d);
        }
        Vec3 v = this.getDeltaMovement().scale(0.8).add(want.scale(0.2));
        if (v.length() > speed) {
            v = v.normalize().scale(speed);
        }
        this.setDeltaMovement(v);
        if (v.horizontalDistanceSqr() > 1.0E-4) {
            float yaw = (float) (Math.atan2(v.z, v.x) * 180 / Math.PI) - 90F;
            this.setYRot(yaw);
            this.setYBodyRot(yaw);
            this.setYHeadRot(yaw);
        }
        this.setXRot((float) (-Math.atan2(v.y, Math.sqrt(v.horizontalDistanceSqr())) * 180 / Math.PI));
    }

    private void fire(ServerLevel level, ShipEntity h) {
        LightShell shell = new LightShell(ModEntities.LIGHT_SHELL.get(), level);
        shell.setOwner(h);
        shell.setPos(getX(), getY(), getZ());
        shell.fireAt(target, damage, this.random.nextFloat() < h.getHitChance(target), false, 0);
        level.addFreshEntity(shell);
        this.playSound(com.deathbelow.shincolle.ModSounds.FIRE_LIGHT.get(), 0.5F, 1.4F);
        ammo--;
        cooldown = 12;
    }

    private void dropBomb(ServerLevel level, ShipEntity h) {
        HeavyShell bomb = new HeavyShell(ModEntities.HEAVY_SHELL.get(), level);
        bomb.setOwner(h);
        bomb.setPos(getX(), getY() - 0.3, getZ());
        bomb.launchDrop(this.getDeltaMovement().scale(0.5), damage, target);
        level.addFreshEntity(bomb);
        ammo--;
        cooldown = 20;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() && this.tickCount % 2 == 0) {
            this.level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.1, getZ(), 0, 0, 0);
        }
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return false;
    }

    /** Shot down: a small burst, then she falls trailing smoke and fire, and explodes where she hits the ground. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        this.noPhysics = false;
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, 0.1, 0.1, 0.1, 0);
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        this.noPhysics = false;
        Vec3 v = this.getDeltaMovement();
        v = new Vec3(v.x * 0.96, Math.max(-1.2, v.y - 0.05), v.z * 0.96);
        this.setDeltaMovement(v);
        this.move(net.minecraft.world.entity.MoverType.SELF, v);
        this.setYRot(this.getYRot() + 18.0F); // spinning down
        if (this.level().isClientSide()) {
            this.level().addParticle(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.2, getZ(), 0, 0.02, 0);
            if (this.deathTime % 2 == 0) {
                this.level().addParticle(ParticleTypes.FLAME, getX(), getY() + 0.2, getZ(), 0, 0, 0);
            }
            return;
        }
        boolean landed = this.onGround() || this.horizontalCollision || this.isInWater() || this.isInLava();
        if (landed || this.deathTime > 200) {
            if (this.level() instanceof ServerLevel server) {
                server.sendParticles(this.isInWater() ? ParticleTypes.SPLASH : ParticleTypes.EXPLOSION, getX(), getY() + 0.2, getZ(),
                        this.isInWater() ? 20 : 2, 0.3, 0.2, 0.3, 0.05);
                server.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.2, getZ(), 10, 0.3, 0.3, 0.3, 0.03);
                server.playSound(null, getX(), getY(), getZ(), this.isInWater() ? net.minecraft.sounds.SoundEvents.GENERIC_SPLASH
                                : net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(), net.minecraft.sounds.SoundSource.HOSTILE,
                        0.6F, 1.4F + this.random.nextFloat() * 0.3F);
            }
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        ShipEntity h = getHost();
        if (h != null && attacker != null && h.isFriendlyTo(attacker)) {
            return false; // own side's shots and splash
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    /** Planes of the four looks; the type decides fighter or bomber. */
    public static Aircraft fighter(EntityType<? extends Aircraft> type, Level level) {
        return new Aircraft(type, level, false);
    }

    public static Aircraft bomber(EntityType<? extends Aircraft> type, Level level) {
        return new Aircraft(type, level, true);
    }
}
