package com.deathbelow.shincolle.entity;

import com.deathbelow.shincolle.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Shared base for every ship (ship girls and abyssals).
 * Right-click with an empty hand: claim an unowned ship, or make your own ship sit/stand.
 * Owned ships follow their owner and fire their guns at whatever attacks the owner,
 * whatever the owner attacks, and whatever attacks them.
 */
public abstract class ShipEntity extends TamableAnimal implements RangedAttackMob {
    private static final float HIT_CHANCE = 0.85F;

    protected ShipEntity(EntityType<? extends ShipEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder shipAttributes(double health, double damage, double speed) {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.ATTACK_DAMAGE, damage)
                .add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    /**
     * This ship's combat settings. Must return a constant: it is called from the Mob constructor
     * (via registerGoals) before subclass fields are initialised.
     */
    public abstract ShipStats stats();

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(3, new RangedAttackGoal(this, 1.0, stats().attackInterval(), stats().attackRange()));
        this.goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.1, 6.0F, 2.0F));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        this.targetSelector.addGoal(3, new HurtByTargetGoal(this));
    }

    /** Cannon shot: instant hit (no projectile), like the original mod's light attacks. */
    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        SoundEvent fire = stats().heavyGuns() ? ModSounds.FIRE_HEAVY.get() : ModSounds.FIRE_LIGHT.get();
        this.playSound(fire, 1.0F, 0.9F + this.random.nextFloat() * 0.2F);

        Vec3 look = this.getLookAngle();
        server.sendParticles(ParticleTypes.LARGE_SMOKE,
                this.getX() + look.x * 0.6, this.getEyeY() - 0.2, this.getZ() + look.z * 0.6,
                stats().heavyGuns() ? 10 : 5, 0.1, 0.1, 0.1, 0.02);

        double tx = target.getX();
        double ty = target.getY(0.5);
        double tz = target.getZ();
        if (this.random.nextFloat() < HIT_CHANCE) {
            float damage = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);
            target.hurtServer(server, this.damageSources().mobAttack(this), damage);
            server.sendParticles(ParticleTypes.EXPLOSION, tx, ty, tz, 1, 0.0, 0.0, 0.0, 0.0);
        } else {
            // Near miss: the shell lands beside the target.
            tx += (this.random.nextDouble() - 0.5) * 3.0;
            tz += (this.random.nextDouble() - 0.5) * 3.0;
            server.sendParticles(ParticleTypes.POOF, tx, target.getY(), tz, 8, 0.3, 0.2, 0.3, 0.02);
        }
        target.playSound(ModSounds.EXPLODE.get(), 0.6F, 0.9F + this.random.nextFloat() * 0.2F);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !player.getItemInHand(hand).isEmpty()) {
            return super.mobInteract(player, hand);
        }
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!this.isTame()) {
            this.tame(player);
            this.level().broadcastEntityEvent(this, (byte) 7); // heart particles
        } else if (this.isOwnedBy(player)) {
            this.setOrderedToSit(!this.isOrderedToSit());
            this.getNavigation().stop();
            this.setTarget(null);
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return stats().voiced() ? ModSounds.IDLE.get() : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return stats().voiced() ? ModSounds.HURT.get() : super.getHurtSound(source);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return stats().voiced() ? ModSounds.DEATH.get() : super.getDeathSound();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 600; // ~30 s, so they don't chatter constantly
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }
}
