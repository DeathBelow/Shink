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
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * A ship's heavy attack (the original "abyss missile"): flies in an arc to where the target will be,
 * then bursts, damaging every enemy within {@link #RADIUS} blocks. Never hurts the shooter's own side.
 */
public class HeavyShell extends Projectile implements ItemSupplier {
    private static final EntityDataAccessor<Float> DATA_GRAVITY = SynchedEntityData.defineId(HeavyShell.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3fc> DATA_START = SynchedEntityData.defineId(HeavyShell.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3fc> DATA_VEL = SynchedEntityData.defineId(HeavyShell.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> DATA_TORPEDO = SynchedEntityData.defineId(HeavyShell.class, EntityDataSerializers.BOOLEAN);
    /** 0 normal shell, 1 cluster bomb (drops bomblets), 2 bomblet. */
    private static final EntityDataAccessor<Integer> DATA_CLUSTER = SynchedEntityData.defineId(HeavyShell.class, EntityDataSerializers.INT);
    private static final net.minecraft.core.particles.DustParticleOptions RED_TRAIL =
            new net.minecraft.core.particles.DustParticleOptions(0xE01818, 1.2F);
    private double radius = RADIUS;
    private static final double TORPEDO_SPEED = 0.5;
    public static final double RADIUS = 3.5;
    private static final double SPEED = 0.7;  // blocks per tick, horizontally
    private static final int MAX_LIFE = 200;

    private float damage;
    private int flightTicks = MAX_LIFE;
    private Entity mainTarget;
    private int age;
    /** Shared by the shells of one salvo: damage dealt so far to each entity. */
    private java.util.Map<LivingEntity, Float> salvo;

    public void setSalvo(java.util.Map<LivingEntity, Float> salvo) {
        this.salvo = salvo;
    }

    public HeavyShell(EntityType<? extends HeavyShell> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_GRAVITY, 0.0F);
        builder.define(DATA_START, new Vector3f());
        builder.define(DATA_VEL, new Vector3f());
        builder.define(DATA_TORPEDO, false);
        builder.define(DATA_CLUSTER, 0);
    }

    /**
     * Cluster bomb (original "Cluster Bomb" shell): on its way it drops a bomblet every 8 ticks
     * (ticks 8-40), each falling along its own arc and bursting for half damage in a smaller blast.
     */
    public void makeCluster() {
        this.entityData.set(DATA_CLUSTER, 1);
        if (salvo == null) {
            salvo = new java.util.HashMap<>();
        }
    }

    private void dropBomblet(ServerLevel server) {
        HeavyShell b = new HeavyShell(ModEntities.HEAVY_SHELL.get(), server);
        b.setOwner(this.getOwner());
        b.setPos(this.getX(), this.getY() - 0.3, this.getZ());
        Vec3 step = positionAt(age).subtract(positionAt(age - 1));
        b.damage = this.damage * 0.5F;
        b.radius = 2.5;
        b.salvo = this.salvo;
        b.flightTicks = MAX_LIFE;
        b.entityData.set(DATA_CLUSTER, 2);
        b.entityData.set(DATA_GRAVITY, 0.06F);
        b.entityData.set(DATA_START, new Vector3f((float) b.getX(), (float) b.getY(), (float) b.getZ()));
        b.entityData.set(DATA_VEL, new Vector3f((float) step.x, (float) Math.min(step.y, 0.1), (float) step.z));
        server.addFreshEntity(b);
    }

    public boolean isTorpedo() {
        return this.entityData.get(DATA_TORPEDO);
    }

    /**
     * Torpedo run: straight along just under the water surface toward where the target will be,
     * a little past it. Several torpedoes fan out.
     */
    public void launchTorpedo(LivingEntity target, float damage, int index, int count) {
        this.damage = damage;
        this.mainTarget = target;
        this.entityData.set(DATA_TORPEDO, true);
        Vec3 from = this.position();
        // Aim at the target's body if it's under water (it runs down to it), else just under its waterline.
        double ty = target.isUnderWater() ? target.getY(0.5) : target.getY() - 0.2;
        Vec3 aim = new Vec3(target.getX(), ty, target.getZ());
        int t = (int) Math.ceil(aim.distanceTo(from) / TORPEDO_SPEED);
        Vec3 move = target.getDeltaMovement();
        aim = aim.add(move.x * t, target.isUnderWater() ? move.y * t : 0, move.z * t);
        Vec3 d = aim.subtract(from);
        double horiz = Math.sqrt(d.x * d.x + d.z * d.z);
        double angle = Math.atan2(d.z, d.x) + (index - (count - 1) / 2.0) * 0.08; // fan
        double len = Math.max(0.5, d.length());
        double hs = TORPEDO_SPEED * horiz / len, vs = TORPEDO_SPEED * d.y / len;
        Vec3 vel = new Vec3(Math.cos(angle) * hs, vs, Math.sin(angle) * hs);
        this.flightTicks = (int) Math.ceil(len / TORPEDO_SPEED) + 6;
        this.entityData.set(DATA_GRAVITY, 0.0F);
        this.entityData.set(DATA_START, new Vector3f((float) from.x, (float) from.y, (float) from.z));
        this.entityData.set(DATA_VEL, new Vector3f((float) vel.x, (float) vel.y, (float) vel.z));
    }

    /** Shell number {@code index} of a salvo: each flies its own arc (higher/lower, left/right) and lands a little apart. */
    public void launchAt(LivingEntity target, float damage, int index) {
        switch (index) {
            case 1 -> launchAt(target, damage, -1.5, 0.35);
            case 2 -> launchAt(target, damage, 1.5, 0.17);
            default -> launchAt(target, damage, 0.0, 0.25);
        }
    }

    /** A bomb released by an aircraft: falls from where it is, carrying some of the plane's speed. */
    public void launchDrop(Vec3 vel, float damage, LivingEntity target) {
        this.damage = damage;
        this.mainTarget = target;
        this.flightTicks = MAX_LIFE;
        Vec3 from = this.position();
        this.entityData.set(DATA_GRAVITY, 0.05F);
        this.entityData.set(DATA_START, new Vector3f((float) from.x, (float) from.y, (float) from.z));
        this.entityData.set(DATA_VEL, new Vector3f((float) vel.x, (float) Math.min(vel.y, 0), (float) vel.z));
    }

    /** Nearly flat shot, for when something overhead blocks the normal arc. */
    public void launchFlat(LivingEntity target, float damage) {
        launchAt(target, damage, 0.0, 0.03);
    }

    /** True if no block lies on the flight path up to just before the aim point. */
    public boolean pathClear() {
        for (int n = 1; n < flightTicks - 1; n++) {
            Vec3 a = positionAt(n - 1), b = positionAt(n);
            if (this.level().clip(new net.minecraft.world.level.ClipContext(a, b, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) {
                return false;
            }
        }
        return true;
    }

    /** Aim at the target's predicted position; the arc rises about a quarter of the distance. */
    public void launchAt(LivingEntity target, float damage) {
        launchAt(target, damage, 0.0, 0.25);
    }

    /**
     * @param side      sideways offset of the landing point (blocks), for salvo spread
     * @param apexShare arc height as a share of the distance
     */
    private void launchAt(LivingEntity target, float damage, double side, double apexShare) {
        this.damage = damage;
        this.mainTarget = target;
        Vec3 from = this.position();
        Vec3 aim = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.2, target.getZ());
        if (side != 0) {
            Vec3 dir = aim.subtract(from);
            Vec3 perp = new Vec3(-dir.z, 0, dir.x).normalize().scale(side);
            aim = aim.add(perp);
        }
        double dxz = Math.sqrt(sq(aim.x - from.x) + sq(aim.z - from.z));
        int t = Math.max(1, (int) Math.ceil(dxz / SPEED));
        // Lead the target by its current movement.
        Vec3 move = target.getDeltaMovement();
        aim = aim.add(move.x * t, 0, move.z * t);
        dxz = Math.sqrt(sq(aim.x - from.x) + sq(aim.z - from.z));
        Vec3 d = aim.subtract(from);
        double g = 0.0;
        Vec3 vel;
        if (dxz <= 4.0) {
            // Close: straight shot.
            t = Math.max(1, (int) Math.ceil(d.length() / SPEED));
            vel = d.scale(1.0 / t);
        } else {
            t = Math.max(1, (int) Math.ceil(dxz / SPEED));
            double apex = d.length() * apexShare;
            g = 8.0 * apex / ((double) t * t);
            // Position after n ticks: start + vel*n - g*n(n+1)/2, which is exactly the aim point at n = t.
            vel = new Vec3(d.x / t, d.y / t + g * (t + 1) / 2.0, d.z / t);
        }
        this.flightTicks = t;
        this.entityData.set(DATA_GRAVITY, (float) g);
        this.entityData.set(DATA_START, new Vector3f((float) from.x, (float) from.y, (float) from.z));
        this.entityData.set(DATA_VEL, new Vector3f((float) vel.x, (float) vel.y, (float) vel.z));
    }

    private static double sq(double v) {
        return v * v;
    }

    /** Current flight direction (for the renderer). */
    public Vec3 flightDirection() {
        Vec3 d = positionAt(age + 1).subtract(positionAt(age));
        return d.lengthSqr() < 1.0E-8 ? new Vec3(0, 0, 1) : d;
    }

    public boolean isBomblet() {
        return this.entityData.get(DATA_CLUSTER) == 2;
    }

    /** Where the shell is after n ticks of flight. */
    private Vec3 positionAt(int n) {
        Vector3fc s = this.entityData.get(DATA_START);
        Vector3fc v = this.entityData.get(DATA_VEL);
        double g = this.entityData.get(DATA_GRAVITY);
        return new Vec3(s.x() + v.x() * n, s.y() + v.y() * n - g * n * (n + 1) / 2.0, s.z() + v.z() * n);
    }

    /**
     * The flight path is computed from the launch (same formula on server and client), and the position is set
     * directly each tick, so nothing else can push the shell off its arc: what you see is what lands.
     */
    @Override
    public void tick() {
        this.setDeltaMovement(Vec3.ZERO); // no built-in movement
        super.tick();
        if (this.isRemoved()) {
            return;
        }
        Vec3 now = this.position();
        Vec3 next = positionAt(++age);
        // Check what lies between here and the next point (blocks, or an enemy in the way).
        this.setDeltaMovement(next.subtract(now));
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        this.setDeltaMovement(Vec3.ZERO);
        if (hit.getType() != HitResult.Type.MISS && !this.level().isClientSide()) {
            this.setPos(hit.getLocation());
            burst();
            return;
        }
        this.setPos(next);
        if (this.level().isClientSide()) {
            if (isTorpedo()) {
                this.level().addParticle(ParticleTypes.BUBBLE, this.getX(), this.getY(), this.getZ(), 0.0, 0.05, 0.0);
                this.level().addParticle(ParticleTypes.FISHING, this.getX(), this.getY() + 0.3, this.getZ(), 0.0, 0.0, 0.0);
            } else if (this.entityData.get(DATA_CLUSTER) > 0) {
                this.level().addParticle(RED_TRAIL, this.getX(), this.getY(), this.getZ(), 0.0, 0.0, 0.0);
            } else {
                this.level().addParticle(ParticleTypes.CLOUD, this.getX(), this.getY(), this.getZ(), 0.0, 0.0, 0.0);
            }
            return;
        }
        // Shells from opposing sides that meet in the air blow each other up (like the original's physical shells).
        // Torpedoes meeting torpedoes under water do the same.
        if (this.getOwner() instanceof ShipEntity me) {
            boolean torp = isTorpedo();
            for (HeavyShell other : this.level().getEntitiesOfClass(HeavyShell.class, this.getBoundingBox().inflate(torp ? 1.0 : 0.6),
                    o -> o != this && !o.isRemoved() && o.isTorpedo() == torp && o.getOwner() instanceof ShipEntity them && !me.isFriendlyTo(them))) {
                other.burst();
                burst();
                return;
            }
        }
        if (this.entityData.get(DATA_CLUSTER) == 1 && age >= 8 && age <= 40 && age % 8 == 0
                && this.level() instanceof ServerLevel server) {
            dropBomblet(server);
        }
        // Reached the aim point (targets on the water have no block to hit), fell into the sea, or flew too long.
        // Torpedoes run only in water: one that breaks the surface (or hits the shore) goes off.
        if (isTorpedo() && age > 2 && !this.isInWater()) {
            burst();
            return;
        }
        if (age >= flightTicks || (this.isInWater() && !isTorpedo()) || age > MAX_LIFE) {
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
            for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius),
                    e -> e.isAlive() && isEnemy(ship, e))) {
                float dmg = damage + ship.specialDamageAgainst(e);
                if (ship.getRandom().nextFloat() < ship.getCritChance()) {
                    dmg *= 1.5F;
                    server.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY(0.5), e.getZ(), 12, 0.3, 0.3, 0.3, 0.2);
                    CombatText.show(server, e, CombatText.CRIT);
                }
                // Shells of one salvo land within a few ticks, inside the target's hurt cooldown, where the game
                // only applies damage above the last hit. Hitting with the running total makes every shell count.
                float total = dmg;
                if (salvo != null) {
                    Float before = salvo.get(e);
                    if (before != null && e.hurtTime > 0) {
                        total = before + dmg;
                    }
                    salvo.put(e, total);
                }
                ship.dealDamage(server, e, this.damageSources().explosion(this, ship), total);
            }
        }
        if (isTorpedo()) {
            server.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 0.5, this.getZ(), 30, 0.6, 0.3, 0.6, 0.2);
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
