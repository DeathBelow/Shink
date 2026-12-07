package com.deathbelow.shincolle.entity;

import com.deathbelow.shincolle.ModSounds;
import com.deathbelow.shincolle.ModItems;
import com.deathbelow.shincolle.ShinColle;
import com.deathbelow.shincolle.equip.Equipment;
import com.deathbelow.shincolle.equip.EquipmentItem;
import com.deathbelow.shincolle.menu.ShipMenu;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Shared base for every ship (ship girls and abyssals).
 * Right-click with an empty hand: claim an unowned ship, or make your own ship sit/stand.
 * Owned ships follow their owner and fire their guns at whatever attacks the owner,
 * whatever the owner attacks, and whatever attacks them.
 */
public abstract class ShipEntity extends TamableAnimal implements RangedAttackMob {
    private static final float HIT_CHANCE = 0.85F;
    public static final int MAX_LEVEL = 150;
    /** Per level, each stat grows by this fraction of its base value. */
    private static final double GROWTH_PER_LEVEL = 0.03;
    private static final Identifier LEVEL_BONUS = Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "level_bonus");

    private static final EntityDataAccessor<Integer> DATA_LEVEL = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_XP = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_PASSIVE = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.BOOLEAN);
    /** Wild = spawned naturally at sea: hostile, can't be claimed, despawns, drops loot. */
    private static final EntityDataAccessor<Boolean> DATA_WILD = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.BOOLEAN);

    // Ship-screen settings
    private static final EntityDataAccessor<Boolean> DATA_ONSIGHT = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_PICKUP = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_FLEE_HP = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FOLLOW_MIN = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FOLLOW_MAX = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    public static final int FOLLOW_MIN_LIMIT = 1, FOLLOW_MAX_LIMIT = 32, FLEE_MAX = 90;
    /** Resupply button tops up to these. */
    public static final int RESUPPLY_AMMO_ITEMS = 8;
    public static final int RESUPPLY_FUEL = 6 * 20 * 60 * 5; // 30 minutes

    private static final EntityDataAccessor<Integer> DATA_KILLS = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_AMMO = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_HEAVY_AMMO = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    /** Bond with her owner, 0..100: grows while she's near you and when you give her treats. Full bond allows marriage. */
    private static final EntityDataAccessor<Integer> DATA_AFFECTION = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_MARRIED = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.BOOLEAN);
    /** Modernization points, 2 bits per stat (0..3): HP, firepower, heavy, defense, reload, evasion. */
    private static final EntityDataAccessor<Integer> DATA_BONUS = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    /** Submarine camouflage: on the water and not firing for a few seconds, she's hard to see and to notice. */
    private static final EntityDataAccessor<Boolean> DATA_CAMO = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.BOOLEAN);
    /** Wild abyssals: size 0 normal, 1 large, 2 boss, 3 huge boss (original scale levels). */
    private static final EntityDataAccessor<Integer> DATA_SIZE = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    /** Work-area job (SiteWork.JOB_*) and her status (SiteWork.ST_*), for her screen and the Operations Table. */
    /** Supply state for the Admiral's Desk: 2 bits each (0 fine, 1 low, 2 out) for ammo, heavy ammo, grudge, mood. */
    private static final EntityDataAccessor<Integer> DATA_SUPPLY = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TASK = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TASK_STATE = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_SITE = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.STRING);
    /** Carriers: aircraft ready on deck (fighters, bombers). */
    private static final EntityDataAccessor<Integer> DATA_AIR_F = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_AIR_B = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_USE_LIGHT = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_USE_HEAVY = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_TURRET = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_MORALE = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FORMATION = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    /** Fleet (Command Scepter) she belongs to: its id and name; empty = none. A ship is in at most one fleet. */
    private static final EntityDataAccessor<String> DATA_FLEET_ID = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_FLEET_NAME = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.STRING);
    private static final Identifier FORMATION_SPEED_ID = Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "formation");
    // Fleet orders (from the Command Scepter): place in the formation, and a guard point instead of following.
    private int formationSlot = -1;
    private BlockPos guardPos;
    private float guardYaw;
    private int appliedFormation = -1;

    // ---- Morale (original values: 0..6000, five levels) ----
    public static final int MORALE_MAX = 6000, MORALE_START = 3000;
    /** Level thresholds: above 5100 excited, above 3900 happy, above 2100 normal, above 900 tired, else exhausted. */
    private static final int[] MORALE_LEVELS = {900, 2100, 3900, 5100};
    // Effects per level (exhausted, tired, normal, happy, excited).
    private static final float[] MORALE_DAMAGE = {0.75F, 0.9F, 1.0F, 1.1F, 1.25F};
    private static final float[] MORALE_FIRE_RATE = {0.8F, 0.9F, 1.0F, 1.1F, 1.2F};
    private static final float[] MORALE_SPEED = {-0.10F, -0.05F, 0F, 0.05F, 0.10F};
    private static final float[] MORALE_DODGE = {-0.05F, -0.02F, 0F, 0.02F, 0.05F};
    private static final float[] MORALE_CRIT = {0F, 0F, 0F, 0.02F, 0.05F};
    private static final Identifier MORALE_SPEED_ID = Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "morale");
    private int appliedMoraleLevel = -1;
    private double lastMoraleX, lastMoraleZ;
    /** Heavy attack: slower than the light guns (original: 120/spd+50 vs 80/spd+20 ticks), damage = this x base firepower. */
    public static final float HEAVY_DELAY_FACTOR = 1.7F, HEAVY_DAMAGE_FACTOR = 2.0F;
    private static final EntityDataAccessor<Integer> DATA_FUEL = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);

    /** Shots per Grudgeful Ammo / Heavy Grudgeful Ammo item. */
    public static final int SHOTS_PER_AMMO = 16;
    public static final int SHOTS_PER_HEAVY_AMMO = 8;
    /** Fuel is counted in ticks of activity; one Grudge = 5 minutes. */
    public static final int FUEL_PER_GRUDGE = 20 * 60 * 5;
    private static final int START_SHOTS_LIGHT = 4 * SHOTS_PER_AMMO;
    private static final int START_SHOTS_HEAVY = 3 * SHOTS_PER_HEAVY_AMMO;
    private static final int START_FUEL = 2 * FUEL_PER_GRUDGE;

    public static final int CARGO_SIZE = 18;
    private final SimpleContainer cargo = new SimpleContainer(CARGO_SIZE);
    /** Work tab: slot 0 her tool (pickaxe, rod, item to cook, Recipe Paper), slot 1 the furnace fuel to use. */
    private final SimpleContainer work = new SimpleContainer(2);
    /** Ticks until her next work step (server only). */
    public int workTimer;

    public SimpleContainer getWork() {
        return work;
    }

    public int getTask() {
        return this.entityData.get(DATA_TASK);
    }

    // ---- work area (Operations Table) ----

    private com.deathbelow.shincolle.block.OpsTableBlockEntity siteCache;
    private int siteCheck;

    /** The Operations Table whose area she works in (server; rechecked every 2 seconds), or null. */
    public com.deathbelow.shincolle.block.OpsTableBlockEntity site() {
        if (this.level().isClientSide()) {
            return null;
        }
        if (this.tickCount >= siteCheck || (siteCache != null && siteCache.isRemoved())) {
            siteCheck = this.tickCount + 40;
            siteCache = isTame() ? com.deathbelow.shincolle.block.OpsTableBlockEntity.find(this) : null;
            int job = siteCache == null ? 0 : siteCache.getJob();
            if (job != getTask()) {
                this.entityData.set(DATA_TASK, job);
            }
            String name = siteCache == null ? "" : (siteCache.getName().isEmpty() ? "-" : siteCache.getName());
            if (!name.equals(this.entityData.get(DATA_SITE))) {
                this.entityData.set(DATA_SITE, name);
            }
        }
        return siteCache != null && siteCache.areaValid() ? siteCache : null;
    }

    public boolean hasSite() {
        return site() != null;
    }

    /** Name of her work area ("" = none, "-" = unnamed), for her screen. */
    public String getSiteName() {
        return this.entityData.get(DATA_SITE);
    }

    /** Status when she isn't actively working (the work goal sets the rest). */
    private void updateWorkState() {
        com.deathbelow.shincolle.block.OpsTableBlockEntity t = site();
        int st = getTaskState();
        if (t == null) {
            st = SiteWork.ST_NO_SITE;
        } else if (!hasFuel()) {
            st = SiteWork.ST_NO_FUEL;
        } else if (getTarget() != null) {
            st = SiteWork.ST_BUSY;
        } else if (isOrderedToSit()) {
            st = SiteWork.ST_IDLE;
        } else if (st == SiteWork.ST_NO_SITE || st == SiteWork.ST_NO_FUEL || st == SiteWork.ST_BUSY) {
            st = SiteWork.ST_IDLE;
        }
        if (st != getTaskState()) {
            setTaskState(st);
        }
    }

    public int getTaskState() {
        return this.entityData.get(DATA_TASK_STATE);
    }

    public void setTaskState(int state) {
        this.entityData.set(DATA_TASK_STATE, state);
    }

    // Equipment: 6 slots; bonuses are summed whenever a slot changes.
    public static final int EQUIP_SLOTS = 6;
    private static final Identifier EQUIP_BONUS = Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "equipment");
    /** Heavy gear can't slow a ship below half her base speed (the original could reach ~0). */
    private static final float MIN_SPEED_FACTOR = -0.5F;
    private static final float MAX_DEFENSE = 0.75F, MAX_DODGE = 0.5F;
    private final SimpleContainer equipment = new SimpleContainer(EQUIP_SLOTS) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return stack.getItem() instanceof EquipmentItem;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            updateEquipment();
        }
    };
    private Equipment.Stats equipStats = Equipment.Stats.NONE;
    /** Gun mounts: chance that one trigger pull fires two (twin mounts) or three (triple/quad turrets) shots. */
    private float doubleShot, tripleShot;
    private boolean hasTorpedoes, hasCluster;
    private int extraFighters, extraBombers;
    private boolean hasFlare, hasSearchlight;
    private static final float SEARCHLIGHT_ACCURACY = 0.15F;
    private float regenBonus;

    protected ShipEntity(EntityType<? extends ShipEntity> type, Level level) {
        super(type, level);
        // Ships stand on water; open water is as good as land for pathing.
        this.setPathfindingMalus(PathType.WATER, 0.0F);
        this.setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
        this.moveControl = new ShipMoveControl(this);
    }

    // ------------------------------------------------------------------ equipment

    public SimpleContainer getEquipment() {
        return equipment;
    }

    /** Sum of all equipped items' bonuses (both sides; the client copy is filled while her screen is open). */
    public Equipment.Stats equipStats() {
        return equipStats;
    }

    private int drums, pumps;

    /** Drum Canister fitted: a crane hauls more per turn and keeps more in stock for her. */
    public boolean hasDrum() {
        return drums > 0;
    }

    private void updateEquipment() {
        Equipment.Stats sum = Equipment.Stats.NONE;
        float dbl = 0, tpl = 0;
        boolean torp = false, cluster = false;
        float regen = 0;
        int ef = 0, eb = 0;
        for (ItemStack stack : equipment.getItems()) {
            if (stack.getItem() instanceof EquipmentItem item) {
                ef += Equipment.extraFighters(item.equipment());
                eb += Equipment.extraBombers(item.equipment());
                sum = sum.plus(item.equipment().stats());
                dbl += Equipment.doubleShotChance(item.equipment());
                tpl += Equipment.tripleShotChance(item.equipment());
                torp |= Equipment.isTorpedo(item.equipment());
                cluster |= Equipment.isClusterBomb(item.equipment());
                regen += Equipment.regenBonus(item.equipment());
            }
        }
        sum = sum.plus(modernizationStats());
        this.equipStats = sum;
        this.doubleShot = Math.min(dbl, 0.6F);
        this.tripleShot = Math.min(tpl, 0.5F);
        this.hasTorpedoes = torp;
        this.hasCluster = cluster;
        boolean flare = false, light = false;
        for (ItemStack stack : equipment.getItems()) {
            if (stack.getItem() instanceof EquipmentItem item) {
                flare |= item.equipment().kind() == Equipment.Kind.FLARE;
                light |= item.equipment().kind() == Equipment.Kind.SEARCHLIGHT;
            }
        }
        this.hasFlare = flare;
        this.hasSearchlight = light;
        int drum = 0, pump = 0;
        for (ItemStack stack : equipment.getItems()) {
            if (stack.getItem() instanceof EquipmentItem item) {
                drum += item.equipment().kind() == Equipment.Kind.DRUM ? 1 : 0;
                pump += item.equipment().kind() == Equipment.Kind.PUMP ? 1 : 0;
            }
        }
        this.drums = drum;
        this.pumps = pump;
        this.regenBonus = regen;
        this.extraFighters = ef;
        this.extraBombers = eb;
        if (this.level().isClientSide()) {
            return;
        }
        setEquipModifier(Attributes.MAX_HEALTH, sum.hp(), AttributeModifier.Operation.ADD_VALUE);
        setEquipModifier(Attributes.ATTACK_DAMAGE, sum.firepower(), AttributeModifier.Operation.ADD_VALUE);
        setEquipModifier(Attributes.MOVEMENT_SPEED, Math.max(MIN_SPEED_FACTOR, sum.speed()), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        setEquipModifier(Attributes.KNOCKBACK_RESISTANCE, sum.knockback(), AttributeModifier.Operation.ADD_VALUE);
        if (this.getHealth() > this.getMaxHealth()) {
            this.setHealth(this.getMaxHealth());
        }
    }

    private void setEquipModifier(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                  double value, AttributeModifier.Operation op) {
        AttributeInstance inst = this.getAttribute(attribute);
        if (inst != null) {
            inst.addOrReplacePermanentModifier(new AttributeModifier(EQUIP_BONUS, value, op));
        }
    }

    /** Ticks between shots, after equipment. */
    public int getAttackInterval() {
        return Math.max(5, Math.round(stats().attackInterval() / (1.0F + Math.max(-0.5F, equipStats.fireRate())) / MORALE_FIRE_RATE[getMoraleLevel()] / formation().fireRate()));
    }

    /** Ticks between heavy shots, after equipment. */
    public int getHeavyAttackInterval() {
        return Math.round(getAttackInterval() * HEAVY_DELAY_FACTOR);
    }

    /** Heavy-shell damage: base firepower (with level) x factor, plus heavy equipment (torpedoes...). */
    public float getHeavyDamage() {
        double base = this.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
        return (float) (((base + base * GROWTH_PER_LEVEL * (getShipLevel() - 1)) * HEAVY_DAMAGE_FACTOR + equipStats.heavy()) * damageMultiplier());
    }

    /** Gun range in blocks, after equipment. */
    public float getAttackRange() {
        return stats().attackRange() + equipStats.range();
    }

    /** Hit chance against this target: anti-air gear helps against planes. */
    public float getHitChance(LivingEntity target) {
        float aa = target instanceof Aircraft ? equipStats.antiAir() * 0.03F : 0F;
        return Mth.clamp(getHitChance() + aa, 0.05F, 1.0F);
    }

    public float getHitChance() {
        float night = hasSearchlight && getTarget() != null && inTheDark(getTarget()) ? SEARCHLIGHT_ACCURACY : 0F;
        return Mth.clamp(HIT_CHANCE + equipStats.accuracy() + formation().accuracy() + night, 0.05F, 1.0F);
    }

    public float getCritChance() {
        return Mth.clamp(equipStats.crit() + MORALE_CRIT[getMoraleLevel()], 0.0F, 1.0F);
    }

    public float getDefense() {
        return Mth.clamp(equipStats.defense() + formation().defense(), 0.0F, MAX_DEFENSE);
    }

    public float getDodge() {
        float sub = isSubmerged() ? SUBMERGED_DODGE : 0F;
        return Mth.clamp(equipStats.dodge() + MORALE_DODGE[getMoraleLevel()] + formation().dodge() + sub, 0.0F, MAX_DODGE);
    }

    // ------------------------------------------------------------------ submarines

    private static final float SUBMERGED_DODGE = 0.2F;

    /** Submarines run submerged on the water: harder to hit, and only ships with anti-sub gear hit them fully. */
    public boolean isSubmarine() {
        return false;
    }

    public boolean isSubmerged() {
        return isSubmarine() && onWater(this);
    }

    private int lastAttackTick = -1000;

    public boolean isCamouflaged() {
        return this.entityData.get(DATA_CAMO);
    }

    /** Camouflaged subs count as invisible for mobs' detection (they notice her only up close). */
    @Override
    public boolean isInvisible() {
        return super.isInvisible() || isCamouflaged();
    }

    /** Foam where she cuts through the water (client only). */
    private void waterFoam() {
        if (!onWater(this) || this.tickCount % 2 != 0) {
            return;
        }
        Vec3 v = this.getDeltaMovement();
        double speed = v.horizontalDistance();
        if (speed < 0.03) {
            return;
        }
        double y = Math.floor(this.getY() - 0.1) + 0.95;
        for (int i = 0; i < 2; i++) {
            double ox = (this.random.nextDouble() - 0.5) * this.getBbWidth();
            double oz = (this.random.nextDouble() - 0.5) * this.getBbWidth();
            this.level().addParticle(ParticleTypes.SPLASH, this.getX() + ox, y, this.getZ() + oz, -v.x, 0.05, -v.z);
        }
        if (this.random.nextInt(3) == 0) {
            this.level().addParticle(ParticleTypes.CLOUD, this.getX() - v.x * 4, y, this.getZ() - v.z * 4, 0, 0.01, 0);
        }
    }

    private int lastDodgeText = -100;
    private double fuelDebt;

    /** Equipment evasion and defense. Damage that ignores armor (falling into the void, /kill...) ignores these too. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_ARMOR) && amount > 0) {
            if (getDodge() > 0 && this.random.nextFloat() < getDodge()) {
                level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY(0.5), this.getZ(), 4, 0.3, 0.2, 0.3, 0.02);
                if (this.tickCount - lastDodgeText >= 10) {
                    lastDodgeText = this.tickCount;
                    CombatText.show(level, this, CombatText.DODGE);
                }
                return false;
            }
            amount *= 1.0F - getDefense();
            if (isSubmerged() && !(source.getEntity() instanceof ShipEntity s && s.equipStats().antiSub() > 0)) {
                amount *= 0.5F; // depth: without anti-sub gear she's hard to hurt
            }
        }
        if (amount >= this.getHealth() && this.isTame() && !this.isWild()
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && useRepairGoddess(level)) {
            return false;
        }
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && this.isTame() && this.isAlive()) {
            if (source.getEntity() != null && source.getEntity() == this.getOwner()) {
                emote(com.deathbelow.shincolle.ModParticles.ANGER, false);
            } else if (this.getHealth() < this.getMaxHealth() * 0.25F) {
                emote(com.deathbelow.shincolle.ModParticles.CRY, false);
            } else if (this.getHealth() < this.getMaxHealth() * 0.5F) {
                emote(com.deathbelow.shincolle.ModParticles.SWEAT, false);
            }
        }
        if (hurt && this.isTame()) {
            addMorale(-5);
        }
        return hurt;
    }

    // ------------------------------------------------------------------ water

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new ShipNavigation(this, level);
    }

    @Override
    public boolean canStandOnFluid(FluidState fluid) {
        return fluid.is(FluidTags.WATER);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            waterFoam();
        }
        if (!this.level().isClientSide()) {
            stayOnWaterSurface();
            if (this.level() instanceof ServerLevel sl) {
                beamChargeEffects(sl);
            }
            boolean camo = isSubmerged() && this.isAlive() && this.tickCount - lastAttackTick > 60;
            if (camo != isCamouflaged()) {
                this.entityData.set(DATA_CAMO, camo);
            }
            if (stats().carrier() && this.isAlive()) {
                if (--planeRecovery <= 0) {
                    planeRecovery = (int) (com.deathbelow.shincolle.ShinColleConfig.get(com.deathbelow.shincolle.ShinColleConfig.PLANE_RECOVERY) * 20
                            / (1.0F + Math.max(0F, equipStats.fireRate()))) + 20;
                    restockAircraft();
                } else if (this.tickCount % 80 == 0) {
                    clampAircraft();
                }
            }
            if (this.tickCount % 20 == 0 && this.isAlive()) {
                engagePlanes();
            }
            if (this.isTame() && !this.isWild()) {
                // Grudge burns while she moves, and while she fights as a turret.
                boolean turretFighting = getTarget() != null && getTarget().isAlive();
                if ((!this.isInSittingPose() || turretFighting) && getFuel() > 0) {
                    fuelDebt += com.deathbelow.shincolle.ShinColleConfig.get(com.deathbelow.shincolle.ShinColleConfig.FUEL_USE);
                    int burn = (int) fuelDebt;
                    fuelDebt -= burn;
                    this.entityData.set(DATA_FUEL, Math.max(0, getFuel() - burn));
                }
                if (this.tickCount % 10 == 0) {
                    followPatrol();
                }
                if (this.tickCount % 100 == 0 && this.isAlive()) {
                    recordForOwner("");
                }
                if (this.tickCount % 128 == 0 && isMarried() && hasFuel() && this.isAlive()) {
                    marriageAura();
                }
                if (this.tickCount % 20 == 0) {
                    greetOwner();
                    restockFromCargo();
                    checkSupplyWarnings();
                }
                if (this.tickCount % 32 == 0 && this.isAlive()) {
                    autoRepair();
                    autoRation();
                }
                if (this.tickCount % 256 == 0 && this.isAlive()) {
                    updateMorale();
                }
                if (this.tickCount % (1200 * com.deathbelow.shincolle.ShinColleConfig.get(com.deathbelow.shincolle.ShinColleConfig.BOND_MINUTES)) == 0
                        && this.isAlive() && this.getOwner() != null
                        && this.getOwner().distanceToSqr(this) < 16 * 16) {
                    addAffection(1); // time spent together
                    if (this.random.nextInt(4) == 0) {
                        emote(com.deathbelow.shincolle.ModParticles.HEART, false);
                    }
                }
                if (getFormationId() != appliedFormation) {
                    appliedFormation = getFormationId();
                    setEquipModifierById(Attributes.MOVEMENT_SPEED, FORMATION_SPEED_ID, formation().speed());
                }
                if (getMoraleLevel() != appliedMoraleLevel) {
                    applyMoraleSpeed();
                }
                // Original: every 256 ticks (~13 s) she recovers 3% of her max HP + 1, more with repair-boosting gear.
                if (this.tickCount % 256 == 0 && this.isAlive() && this.getHealth() < this.getMaxHealth()) {
                    this.heal((this.getMaxHealth() * 0.03F + 1.0F) * getRegenMultiplier());
                }
                if (isPickupEnabled() && this.isAlive() && this.tickCount % 5 == 0) {
                    collectNearbyItems();
                }
                // Ran dry mid-fight: let go and stop chasing (the ranged goal keeps its own target).
                if (!canFight() && this.getTarget() != null) {
                    this.setTarget(null);
                    this.getNavigation().stop();
                }
            }
        }
    }

    /**
     * Keeps the ship standing on top of the water. Vanilla fluid-standing only catches entities
     * landing from above, so a ship that walks in from the shore or spawns in water would otherwise
     * sink and walk along the bottom.
     */
    private void stayOnWaterSurface() {
        double surface = waterSurfaceBelowOrAt();
        if (Double.isNaN(surface)) {
            this.setNoGravity(false);
            return;
        }
        double y = this.getY();
        if (y > surface + 0.05) {
            // Above the water (jumping, stepping off a ledge): normal physics.
            this.setNoGravity(false);
            return;
        }
        if (y < surface) {
            // Rise smoothly to the surface (fast enough for deep water, no teleport).
            this.setPos(this.getX(), Math.min(surface, y + 0.3), this.getZ());
        }
        Vec3 motion = this.getDeltaMovement();
        if (motion.y < 0) {
            this.setDeltaMovement(motion.x, 0.0, motion.z);
        }
        this.setNoGravity(true);
        this.setOnGround(true);
        this.fallDistance = 0;
    }

    /** Y of the water surface in the column at the ship's feet, or NaN if there's no water there. */
    private double waterSurfaceBelowOrAt() {
        BlockPos pos = BlockPos.containing(this.getX(), this.getY() - 0.1, this.getZ());
        if (!this.level().getFluidState(pos).is(FluidTags.WATER)) {
            return Double.NaN;
        }
        BlockPos top = pos;
        for (int i = 0; i < 64 && this.level().getFluidState(top.above()).is(FluidTags.WATER); i++) {
            top = top.above();
        }
        return top.getY() + this.level().getFluidState(top).getHeight(this.level(), top);
    }

    // ------------------------------------------------------------------ level / xp

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LEVEL, 1);
        builder.define(DATA_XP, 0);
        builder.define(DATA_PASSIVE, false);
        builder.define(DATA_WILD, false);
        builder.define(DATA_ONSIGHT, true);
        builder.define(DATA_PICKUP, true);
        builder.define(DATA_FLEE_HP, 35);
        builder.define(DATA_FOLLOW_MIN, 3);
        builder.define(DATA_FOLLOW_MAX, 12);
        builder.define(DATA_KILLS, 0);
        builder.define(DATA_AMMO, 0);
        builder.define(DATA_HEAVY_AMMO, 0);
        builder.define(DATA_AIR_F, 0);
        builder.define(DATA_CAMO, false);
        builder.define(DATA_SIZE, 0);
        builder.define(DATA_TASK, 0);
        builder.define(DATA_SUPPLY, 0);
        builder.define(DATA_TASK_STATE, SiteWork.ST_NO_SITE);
        builder.define(DATA_SITE, "");
        builder.define(DATA_AFFECTION, 0);
        builder.define(DATA_MARRIED, false);
        builder.define(DATA_BONUS, 0);
        builder.define(DATA_AIR_B, 0);
        builder.define(DATA_USE_LIGHT, true);
        builder.define(DATA_USE_HEAVY, true);
        builder.define(DATA_TURRET, true);
        builder.define(DATA_MORALE, MORALE_START);
        builder.define(DATA_FORMATION, 0);
        builder.define(DATA_FLEET_ID, "");
        builder.define(DATA_FLEET_NAME, "");
        builder.define(DATA_FUEL, 0);
    }

    public int getShipLevel() {
        return this.entityData.get(DATA_LEVEL);
    }

    public int getXp() {
        return this.entityData.get(DATA_XP);
    }

    public static int xpToNextLevel(int level) {
        return 20 + level * 10;
    }

    /** Gives XP and handles level-ups. Server side only. */
    public void addXp(int amount) {
        if (this.level().isClientSide() || amount <= 0) {
            return;
        }
        int level = getShipLevel();
        int xp = getXp() + amount;
        boolean leveled = false;
        while (level < levelCap() && xp >= xpToNextLevel(level)) {
            xp -= xpToNextLevel(level);
            level++;
            leveled = true;
        }
        if (level >= levelCap()) {
            xp = 0;
        }
        this.entityData.set(DATA_XP, xp);
        if (leveled) {
            setShipLevel(level);
            this.setHealth(this.getMaxHealth());
            this.playSound(ModSounds.LEVEL_UP.get(), 1.0F, 1.0F);
            emote(com.deathbelow.shincolle.ModParticles.NOTE, true);
            if (this.level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY(1.0), this.getZ(), 12, 0.4, 0.4, 0.4, 0.0);
            }
            if (this.getOwner() instanceof ServerPlayer owner) {
                owner.sendSystemMessage(Component.translatable("message.shincolle.level_up", this.getDisplayName(), level), true);
            }
        }
    }

    public void setShipLevel(int level) {
        level = Mth.clamp(level, 1, MAX_LEVEL);
        this.entityData.set(DATA_LEVEL, level);
        applyLevelBonus(Attributes.MAX_HEALTH, level);
        applyLevelBonus(Attributes.ATTACK_DAMAGE, level);
        updateBossName();
    }

    private void updateBossName() {
        if (bossBar != null) {
            bossBar.setName(this.getDisplayName().copy().append(" Lv " + getShipLevel()));
        }
    }

    private void applyLevelBonus(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, int level) {
        AttributeInstance inst = this.getAttribute(attribute);
        if (inst != null) {
            double bonus = inst.getBaseValue() * GROWTH_PER_LEVEL * (level - 1);
            inst.addOrReplacePermanentModifier(new AttributeModifier(LEVEL_BONUS, bonus, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    /**
     * While she deals damage, the game must not credit her owner with the hit (tamed animals normally pass their
     * kills to their owner, which made ship kills trigger player advancements like "Sniper Duel").
     */
    private boolean noOwnerCredit;

    @Override
    public boolean isTame() {
        return !noOwnerCredit && super.isTame();
    }

    /** All ship damage goes through here: her kills are hers, not her owner's. */
    public boolean dealDamage(ServerLevel level, LivingEntity victim, DamageSource source, float amount) {
        noOwnerCredit = true;
        boolean hurt;
        try {
            hurt = victim.hurtServer(level, source, amount);
        } finally {
            noOwnerCredit = false;
        }
        if (hurt && victim.isAlive()) {
            onHitEffects(victim);
        }
        return hurt;
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim, DamageSource source) {
        noOwnerCredit = false;
        // XP scales with how tough the victim was.
        addXp(Math.max(1, Math.round(victim.getMaxHealth() * (1.0F + Math.max(0.0F, equipStats.xp())))));
        addMorale(20);
        this.entityData.set(DATA_KILLS, getKills() + 1);
        if (this.isTame() && this.random.nextInt(3) == 0) {
            emote(com.deathbelow.shincolle.ModParticles.NOTE, false); // got one!
        }
        return super.killedEntity(level, victim, source);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("ShipLevel", getShipLevel());
        out.putInt("ShipXp", getXp());
        out.putBoolean("ShipPassive", isPassive());
        out.putBoolean("ShipWild", isWild());
        out.putInt("ShipAmmo", getAmmo());
        out.putInt("ShipHeavyAmmo", getHeavyAmmo());
        out.putInt("ShipAirF", getFightersReady());
        out.putInt("ShipAffection", getAffection());
        out.putInt("ShipSize", getSize());
        out.putBoolean("ShipMarried", isMarried());
        out.putInt("ShipBonus", this.entityData.get(DATA_BONUS));
        out.putInt("ShipAirB", getBombersReady());
        out.putBoolean("ShipUseLight", usesLightGuns());
        out.putBoolean("ShipUseHeavy", usesHeavyGuns());
        out.putBoolean("ShipTurret", isTurretMode());
        out.putInt("ShipMorale", getMorale());
        out.putInt("ShipFormation", getFormationId());
        out.putString("ShipFleetId", getFleetId());
        out.putString("ShipFleetName", getFleetName());
        out.putInt("ShipFormationSlot", formationSlot);
        if (guardPos != null) {
            out.putInt("ShipGuardX", guardPos.getX());
            out.putInt("ShipGuardY", guardPos.getY());
            out.putInt("ShipGuardZ", guardPos.getZ());
            out.putFloat("ShipGuardYaw", guardYaw);
        }
        out.putInt("ShipFuel", getFuel());
        out.putInt("ShipKills", getKills());
        out.putBoolean("ShipOnsight", isOnsight());
        out.putBoolean("ShipPickup", isPickupEnabled());
        out.putInt("ShipFleeHp", getFleeHp());
        out.putInt("ShipFollowMin", getFollowMin());
        out.putInt("ShipFollowMax", getFollowMax());
        ContainerHelper.saveAllItems(out.child("ShipCargo"), cargo.getItems());
        ContainerHelper.saveAllItems(out.child("ShipEquip"), equipment.getItems());
        ContainerHelper.saveAllItems(out.child("ShipWork"), work.getItems());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        setShipLevel(in.getIntOr("ShipLevel", 1));
        this.entityData.set(DATA_XP, in.getIntOr("ShipXp", 0));
        setPassive(in.getBooleanOr("ShipPassive", false));
        setWild(in.getBooleanOr("ShipWild", false));
        int ammo = in.getIntOr("ShipAmmo", -1);
        int fuel = in.getIntOr("ShipFuel", -1);
        int heavy = in.getIntOr("ShipHeavyAmmo", -1);
        if (ammo < 0 || fuel < 0) {
            // Saved before ammo/fuel existed: give the starting supply instead of an empty ship.
            ammo = START_SHOTS_LIGHT;
            heavy = START_SHOTS_HEAVY;
            fuel = START_FUEL;
        } else if (heavy < 0) {
            // Saved when each ship had one ammo type: battleships kept heavy shells in "ShipAmmo".
            if (stats().heavyGuns()) {
                heavy = ammo;
                ammo = START_SHOTS_LIGHT;
            } else {
                heavy = START_SHOTS_HEAVY;
            }
        }
        this.entityData.set(DATA_HEAVY_AMMO, heavy);
        this.entityData.set(DATA_AIR_F, in.getIntOr("ShipAirF", 4));
        this.entityData.set(DATA_AFFECTION, in.getIntOr("ShipAffection", 0));
        if (in.getIntOr("ShipSize", 0) > 0) {
            setSize(in.getIntOr("ShipSize", 0));
        }
        this.entityData.set(DATA_MARRIED, in.getBooleanOr("ShipMarried", false));
        this.entityData.set(DATA_BONUS, in.getIntOr("ShipBonus", 0));
        updateEquipment();
        this.entityData.set(DATA_AIR_B, in.getIntOr("ShipAirB", 2));
        this.entityData.set(DATA_USE_LIGHT, in.getBooleanOr("ShipUseLight", true));
        this.entityData.set(DATA_USE_HEAVY, in.getBooleanOr("ShipUseHeavy", true));
        this.entityData.set(DATA_TURRET, in.getBooleanOr("ShipTurret", true));
        this.entityData.set(DATA_MORALE, in.getIntOr("ShipMorale", MORALE_START));
        this.entityData.set(DATA_FORMATION, in.getIntOr("ShipFormation", 0));
        this.entityData.set(DATA_FLEET_ID, in.getStringOr("ShipFleetId", ""));
        this.entityData.set(DATA_FLEET_NAME, in.getStringOr("ShipFleetName", ""));
        formationSlot = in.getIntOr("ShipFormationSlot", -1);
        guardPos = in.getInt("ShipGuardY").isPresent()
                ? new BlockPos(in.getIntOr("ShipGuardX", 0), in.getIntOr("ShipGuardY", 0), in.getIntOr("ShipGuardZ", 0)) : null;
        guardYaw = in.getFloatOr("ShipGuardYaw", 0F);
        setOnsight(in.getBooleanOr("ShipOnsight", true));
        setPickupEnabled(in.getBooleanOr("ShipPickup", true));
        setFleeHp(in.getIntOr("ShipFleeHp", 35));
        this.entityData.set(DATA_FOLLOW_MAX, Mth.clamp(in.getIntOr("ShipFollowMax", 12), 2, FOLLOW_MAX_LIMIT));
        this.entityData.set(DATA_FOLLOW_MIN, Mth.clamp(in.getIntOr("ShipFollowMin", 3), 1, getFollowMax() - 1));
        this.entityData.set(DATA_KILLS, in.getIntOr("ShipKills", 0));
        this.entityData.set(DATA_AMMO, ammo);
        this.entityData.set(DATA_FUEL, fuel);
        in.child("ShipCargo").ifPresent(c -> ContainerHelper.loadAllItems(c, cargo.getItems()));
        in.child("ShipEquip").ifPresent(c -> ContainerHelper.loadAllItems(c, equipment.getItems()));
        in.child("ShipWork").ifPresent(c -> ContainerHelper.loadAllItems(c, work.getItems()));
        updateEquipment();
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
        this.goalSelector.addGoal(0, new ShipGoals.HoldForViewer(this));
        this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(2, new ShipGoals.Flee(this));
        this.goalSelector.addGoal(3, new ShipGoals.RangedAttack(this, false));
        this.goalSelector.addGoal(3, new ShipGoals.RangedAttack(this, true)); // sitting: fire without moving
        this.goalSelector.addGoal(3, new SiteWork.Goal(this));
        this.goalSelector.addGoal(4, new ShipGoals.Follow(this));
        this.goalSelector.addGoal(5, new ShipGoals.Pickup(this));
        this.goalSelector.addGoal(6, new ShipGoals.SmallTalk(this));
        this.goalSelector.addGoal(6, new RandomStrollGoal(this, 0.8) {
            @Override
            public boolean canUse() {
                return !inFormation() && !hasSite() && super.canUse(); // ships in formation or at work keep their place
            }
        });
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new ShipGoals.OwnerAssist(this));
        this.targetSelector.addGoal(3, new HurtByTargetGoal(this));
        // Owned ships: engage wild abyssals on sight.
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, ShipEntity.class, true,
                (target, level) -> this.isTame() && !this.isPassive() && this.isOnsight() && target instanceof ShipEntity s && s.isWild()));
        // Owned ships: also hostile monsters (zombies, skeletons, ...) on sight.
        this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, net.minecraft.world.entity.Mob.class, true,
                (target, level) -> this.isTame() && !this.isWild() && !this.isPassive() && this.isOnsight()
                        && target instanceof net.minecraft.world.entity.monster.Enemy && !(target instanceof ShipEntity)
                        && !ownerIgnores(target)));
        // Enemy aircraft on sight (owned ships: abyssal planes; wild ships: the player's planes).
        this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, Aircraft.class, true,
                (target, level) -> !this.isPassive() && (this.isWild() || this.isOnsight()) && !this.isFriendlyTo(target)));
        // Wild ships: hunt players and owned ships.
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Player.class, true,
                (target, level) -> this.isWild()));
        this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, ShipEntity.class, true,
                (target, level) -> this.isWild() && target instanceof ShipEntity s && s.isTame()));
    }

    /** Combat off: never take a target, whatever tries to set one (retaliation, owner's fights...). */
    @Override
    public void setTarget(LivingEntity target) {
        // Combat off, or out of ammo/fuel: don't lock onto anything.
        LivingEntity before = this.getTarget();
        super.setTarget(isPassive() || !canFight() || isFleeing() ? null : target);
        if (target != null && before == null && this.getTarget() == target && this.isTame()) {
            emote(com.deathbelow.shincolle.ModParticles.EXCLAIM, false); // "!" when she starts a fight
        }
    }

    /** Light guns: instant hit (no projectile), like the original mod's light attacks. Uses ammo. */
    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        // The ranged goal remembers its target, so also refuse to fire here when combat is off.
        if (!(this.level() instanceof ServerLevel server) || isPassive() || !canFight() || !canUseLight()) {
            return;
        }
        lastAttackTick = this.tickCount;
        if (friendInLineOfFire(target)) {
            return; // hold fire: a friend is in the way (no ammo spent)
        }
        if (stats().carrier()) {
            if (launchAircraft(server, target, false) && usesSupplies()) {
                this.entityData.set(DATA_AMMO, getAmmo() - 1);
                addMorale(-4);
            }
            return;
        }
        if (usesSupplies()) {
            this.entityData.set(DATA_AMMO, getAmmo() - 1);
            addMorale(-4);
        }
        SoundEvent fire = stats().heavyGuns() ? ModSounds.FIRE_HEAVY.get() : ModSounds.FIRE_LIGHT.get();
        this.playSound(fire, 1.0F, 0.9F + this.random.nextFloat() * 0.2F);

        Vec3 look = this.getLookAngle();
        server.sendParticles(ParticleTypes.LARGE_SMOKE,
                this.getX() + look.x * 0.6, this.getEyeY() - 0.2, this.getZ() + look.z * 0.6,
                stats().heavyGuns() ? 10 : 5, 0.1, 0.1, 0.1, 0.02);

        int shots = rollShots();
        if (shots > 1) {
            CombatText.show(server, this, shots == 3 ? CombatText.TRIPLE : CombatText.DOUBLE);
        }
        float damage = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * damageMultiplier();
        java.util.Map<LivingEntity, Float> salvo = shots > 1 ? new java.util.HashMap<>() : null;
        for (int i = 0; i < shots; i++) {
            if (i > 0) {
                this.playSound(fire, 0.8F, 1.0F + i * 0.1F); // the extra barrels
            }
            LightShell shell = new LightShell(ModEntities.LIGHT_SHELL.get(), server);
            shell.setOwner(this);
            shell.setSalvo(salvo);
            shell.setPos(this.getX() + look.x * 0.5, this.getEyeY() - 0.15, this.getZ() + look.z * 0.5);
            boolean hit = this.random.nextFloat() < getHitChance(target);
            shell.fireAt(target, damage, hit, stats().heavyGuns(), (i - (shots - 1) / 2.0) * 0.25);
            server.addFreshEntity(shell);
        }
    }

    /**
     * Heavy attack: an arcing shell (the original's "abyss missile") that bursts on impact and damages
     * enemies around it. Aimed where the target will be. Uses heavy ammo.
     */
    public void performHeavyAttack(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel server) || isPassive() || !canFight() || !canUseHeavy()) {
            return;
        }
        lastAttackTick = this.tickCount;
        if (hasBeamCannon()) {
            beamAttack(server, target);
            return;
        }
        if (stats().carrier()) {
            if (launchAircraft(server, target, true) && usesSupplies()) {
                this.entityData.set(DATA_HEAVY_AMMO, getHeavyAmmo() - 1);
                addMorale(-6);
            }
            return;
        }
        boolean torpedo = canLaunchTorpedoAt(target);
        if (isSubmarine() && !torpedo) {
            return; // submarines' heavy weapon is torpedoes only: no target on the water, no heavy attack
        }
        int shots = rollShots();
        java.util.Map<LivingEntity, Float> salvo = shots > 1 ? new java.util.HashMap<>() : null;
        java.util.List<HeavyShell> ready = new java.util.ArrayList<>();
        for (int i = 0; i < shots; i++) {
            HeavyShell shell = new HeavyShell(ModEntities.HEAVY_SHELL.get(), server);
            shell.setOwner(this);
            shell.setSalvo(salvo);
            if (torpedo) {
                shell.setPos(this.getX(), this.getY() - 0.3, this.getZ());
                shell.launchTorpedo(target, getHeavyDamage(), i, shots);
            } else {
                shell.setPos(this.getX(), this.getY() + this.getBbHeight() * 0.8, this.getZ());
                shell.launchAt(target, getHeavyDamage(), i);
                // A roof or wall in the arc's way: try a flat shot; if that's blocked too, hold this shell.
                if (!shell.pathClear()) {
                    shell.launchFlat(target, getHeavyDamage());
                    if (!shell.pathClear()) {
                        continue;
                    }
                }
                if (hasCluster) {
                    shell.makeCluster();
                }
            }
            ready.add(shell);
        }
        if (ready.isEmpty()) {
            return; // nothing could get through: no ammo spent
        }
        if (usesSupplies()) {
            this.entityData.set(DATA_HEAVY_AMMO, getHeavyAmmo() - 1);
            addMorale(-6);
        }
        shots = ready.size();
        ready.forEach(server::addFreshEntity);
        if (torpedo) {
            this.playSound(net.minecraft.sounds.SoundEvents.PLAYER_SPLASH, 0.8F, 1.2F);
            server.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY(), this.getZ(), 12, 0.3, 0.1, 0.3, 0.1);
        } else {
            this.playSound(ModSounds.FIRE_HEAVY.get(), 1.0F, 0.8F + this.random.nextFloat() * 0.2F);
            server.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + this.getBbHeight() * 0.8, this.getZ(),
                    10 * shots, 0.15, 0.15, 0.15, 0.03);
        }
    }

    // ------------------------------------------------------------------ emotions

    private int lastEmote = -100;

    /** Show an emotion bubble over her head (at most one every 2 seconds unless forced). */
    public void emote(java.util.function.Supplier<net.minecraft.core.particles.SimpleParticleType> type, boolean force) {
        if (!(this.level() instanceof ServerLevel server) || (!force && this.tickCount - lastEmote < 40)) {
            return;
        }
        lastEmote = this.tickCount;
        server.sendParticles(type.get(), this.getX(), this.getY() + this.getBbHeight() + 0.45, this.getZ(), 1, 0, 0, 0, 0);
    }

    // ------------------------------------------------------------------ bond, marriage, modernization

    public static final int MAX_AFFECTION = 100, UNMARRIED_LEVEL_CAP = 100;
    private static final String[] BONUS_KEYS = {"hp", "firepower", "heavy", "defense", "reload", "dodge"};
    private static final int BONUS_MAX = 3;

    public int getAffection() { return this.entityData.get(DATA_AFFECTION); }
    public boolean isMarried() { return this.entityData.get(DATA_MARRIED); }

    /** Unmarried ships stop at level 100; marriage lifts the cap to 150. */
    public int levelCap() { return isMarried() ? MAX_LEVEL : UNMARRIED_LEVEL_CAP; }

    public void addAffection(int amount) {
        this.entityData.set(DATA_AFFECTION, Mth.clamp(getAffection() + amount, 0, MAX_AFFECTION));
    }

    public int bonusPoints(int stat) {
        return (this.entityData.get(DATA_BONUS) >> (stat * 2)) & 3;
    }

    public int totalBonusPoints() {
        int n = 0;
        for (int i = 0; i < BONUS_KEYS.length; i++) {
            n += bonusPoints(i);
        }
        return n;
    }

    /** What the modernization points add: +4 HP, +0.75 light / +1.5 heavy damage, +2% defense, +5% reload, +2% evasion each. */
    private Equipment.Stats modernizationStats() {
        return new Equipment.Stats(bonusPoints(0) * 4F, bonusPoints(1) * 0.75F, bonusPoints(2) * 1.5F, bonusPoints(3) * 0.02F,
                bonusPoints(4) * 0.05F, 0, 0, 0, 0, bonusPoints(5) * 0.02F, 0, 0, 0, 0);
    }

    /** Adds one modernization point to a random stat that isn't full; returns its key, or null if all are full. */
    public String addRandomBonus() {
        java.util.List<Integer> open = new java.util.ArrayList<>();
        for (int i = 0; i < BONUS_KEYS.length; i++) {
            if (bonusPoints(i) < BONUS_MAX) {
                open.add(i);
            }
        }
        if (open.isEmpty()) {
            return null;
        }
        int stat = open.get(this.random.nextInt(open.size()));
        this.entityData.set(DATA_BONUS, this.entityData.get(DATA_BONUS) + (1 << (stat * 2)));
        updateEquipment();
        return BONUS_KEYS[stat];
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == DATA_BONUS && this.level().isClientSide()) {
            updateEquipment();
        }
    }

    private void say(Player player, Component msg) {
        if (player instanceof ServerPlayer sp) {
            sp.sendSystemMessage(msg, true);
        }
    }

    /** Marriage Ring: needs full bond. Lifts the level cap to 150, adds 3 modernization points, fills morale. */
    private InteractionResult useRing(Player player, ItemStack held) {
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (isMarried()) {
            say(player, Component.translatable("message.shincolle.ring.already", getDisplayName()));
            return InteractionResult.FAIL;
        }
        if (getAffection() < MAX_AFFECTION) {
            say(player, Component.translatable("message.shincolle.ring.bond", getDisplayName(), getAffection(), MAX_AFFECTION));
            return InteractionResult.FAIL;
        }
        this.entityData.set(DATA_MARRIED, true);
        player.setData(com.deathbelow.shincolle.ModAttachments.MARRIAGES, player.getData(com.deathbelow.shincolle.ModAttachments.MARRIAGES) + 1);
        for (int i = 0; i < 3; i++) {
            addRandomBonus();
        }
        this.entityData.set(DATA_MORALE, MORALE_MAX);
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        ServerLevel server = (ServerLevel) this.level();
        server.sendParticles(ParticleTypes.HEART, this.getX(), this.getY(1.0) + 0.3, this.getZ(), 16, 0.6, 0.5, 0.6, 0.0);
        emote(com.deathbelow.shincolle.ModParticles.HEART, true);
        this.playSound(ModSounds.LEVEL_UP.get(), 1.0F, 1.2F);
        player.sendSystemMessage(Component.translatable("message.shincolle.ring.married", getDisplayName()).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
        return InteractionResult.SUCCESS_SERVER;
    }

    /** Modernization Kit: one random stat point (each stat up to 3). */
    private InteractionResult useModernKit(Player player, ItemStack held) {
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        String stat = addRandomBonus();
        if (stat == null) {
            say(player, Component.translatable("message.shincolle.modern.full", getDisplayName()));
            return InteractionResult.FAIL;
        }
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        ((ServerLevel) this.level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY(1.0), this.getZ(), 10, 0.4, 0.4, 0.4, 0.0);
        this.playSound(ModSounds.LEVEL_UP.get(), 0.8F, 1.4F);
        say(player, Component.translatable("message.shincolle.modern.done", getDisplayName(),
                Component.translatable("gui.shincolle.bonus." + stat)));
        return InteractionResult.SUCCESS_SERVER;
    }

    private int kaitaiArmedTick = -1000;

    /** Kaitai Hammer: dismantle her for materials (asks to confirm first). Her cargo and equipment drop. */
    private InteractionResult useKaitaiHammer(Player player, ItemStack held) {
        if (!(this.level() instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        if (this.tickCount - kaitaiArmedTick > 60) {
            kaitaiArmedTick = this.tickCount;
            say(player, Component.translatable("message.shincolle.kaitai.confirm", getDisplayName()).withStyle(net.minecraft.ChatFormatting.RED));
            emote(com.deathbelow.shincolle.ModParticles.SWEAT, true);
            return InteractionResult.SUCCESS_SERVER;
        }
        boolean large = this.getAttributeBaseValue(Attributes.MAX_HEALTH) >= 50;
        int base = large ? 30 : 8;
        net.minecraft.world.item.Item[] mats = {ModItems.GRUDGE.get(), ModItems.ABYSS_METAL.get(), ModItems.AMMO.get(), ModItems.POLYMETAL.get()};
        for (net.minecraft.world.item.Item m : mats) {
            this.spawnAtLocation(server, new ItemStack(m, base + this.random.nextInt(base)));
        }
        Containers.dropContents(server, this, cargo);
        Containers.dropContents(server, this, equipment);
        Containers.dropContents(server, this, work);
        held.hurtAndBreak(1, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        server.sendParticles(ParticleTypes.POOF, this.getX(), this.getY(0.5), this.getZ(), 20, 0.4, 0.6, 0.4, 0.05);
        this.playSound(net.minecraft.sounds.SoundEvents.ANVIL_DESTROY, 0.8F, 1.2F);
        say(player, Component.translatable("message.shincolle.kaitai.done", getDisplayName()));
        recordForOwner("removed");
        this.discard();
        return InteractionResult.SUCCESS_SERVER;
    }

    /** Ship Capsule: pack her into the capsule as she is (no level loss). */
    private InteractionResult useCapsule(Player player, ItemStack held) {
        if (!(this.level() instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        if (getViewer() != null) {
            return InteractionResult.FAIL;
        }
        // She stays in her fleet: she keeps her identity in the capsule, so the scepter finds her again once deployed.
        net.minecraft.world.level.storage.TagValueOutput out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
                net.minecraft.util.ProblemReporter.DISCARDING, server.registryAccess());
        this.saveWithoutId(out);
        net.minecraft.nbt.CompoundTag tag = out.buildResult(); // keeps her UUID: she's the same ship (fleets still know her)
        ItemStack filled = com.deathbelow.shincolle.item.ShipCapsuleItem.fill(this, tag);
        recordForOwner("capsule");
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        if (!player.getInventory().add(filled)) {
            this.spawnAtLocation(server, filled);
        }
        server.sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY(0.5), this.getZ(), 30, 0.3, 0.6, 0.3, 0.2);
        this.playSound(net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT, 0.6F, 1.4F);
        this.discard();
        return InteractionResult.SUCCESS_SERVER;
    }

    // ------------------------------------------------------------------ charged beam cannon

    private boolean beamCharged;

    /** Ships with a beam cannon (the original's Yamato Cannon; no ship has it yet): heavy attacks first charge up, the next one fires a piercing beam. */
    public boolean hasBeamCannon() {
        return false;
    }

    private void beamAttack(ServerLevel server, LivingEntity target) {
        if (!beamCharged) {
            beamCharged = true;
            this.playSound(net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE, 1.2F, 1.4F);
            emote(com.deathbelow.shincolle.ModParticles.EXCLAIM, true);
            return;
        }
        beamCharged = false;
        if (usesSupplies()) {
            this.entityData.set(DATA_HEAVY_AMMO, getHeavyAmmo() - 1);
            addMorale(-6);
        }
        Vec3 from = new Vec3(this.getX(), this.getY() + this.getBbHeight() * 0.6, this.getZ());
        Vec3 to = new Vec3(target.getX(), target.getY(0.5), target.getZ());
        Vec3 dir = to.subtract(from).normalize();
        double length = Math.max(from.distanceTo(to) + 6, getAttackRange() + 4);
        Vec3 end = from.add(dir.scale(length));
        // Damage everything hostile along the beam (it passes through blocks, like the original).
        float dmg = getHeavyDamage() * 2.5F;
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(from, end).inflate(1.5);
        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && isBeamEnemy(e, target))) {
            Vec3 p = e.position().add(0, e.getBbHeight() * 0.5, 0);
            double t = Mth.clamp(p.subtract(from).dot(dir), 0, length);
            if (from.add(dir.scale(t)).distanceTo(p) > 1.2 + e.getBbWidth() * 0.5) {
                continue;
            }
            float d = dmg + specialDamageAgainst(e);
            if (this.random.nextFloat() < getCritChance()) {
                d *= 1.5F;
                CombatText.show(server, e, CombatText.CRIT);
            }
            dealDamage(server, e, this.damageSources().indirectMagic(this, this), d);
        }
        // Beam: a thick white-pink line, a flash at both ends.
        net.minecraft.core.particles.DustParticleOptions core = new net.minecraft.core.particles.DustParticleOptions(0xFFF4FA, 4.0F);
        net.minecraft.core.particles.DustParticleOptions glow = new net.minecraft.core.particles.DustParticleOptions(0xFF7FB0, 2.0F);
        for (double t = 0.5; t < length; t += 0.4) {
            Vec3 p = from.add(dir.scale(t));
            server.sendParticles(core, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0);
            server.sendParticles(glow, p.x, p.y, p.z, 1, 0.25, 0.25, 0.25, 0);
        }
        server.sendParticles(net.minecraft.core.particles.ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFFF0F8), from.x, from.y, from.z, 1, 0, 0, 0, 0);
        server.sendParticles(ParticleTypes.EXPLOSION, to.x, to.y, to.z, 3, 0.5, 0.5, 0.5, 0);
        this.playSound(net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(), 1.5F, 1.6F);
        this.playSound(net.minecraft.sounds.SoundEvents.BEACON_DEACTIVATE, 1.0F, 2.0F);
    }

    /** Same side rules as heavy shell splash: the target, monsters, and the other side. */
    private boolean isBeamEnemy(LivingEntity e, LivingEntity mainTarget) {
        if (isFriendlyTo(e)) {
            return false;
        }
        if (e == mainTarget || e instanceof net.minecraft.world.entity.monster.Enemy) {
            return true;
        }
        if (isWild()) {
            return e instanceof Player || (e instanceof ShipEntity s && s.isTame());
        }
        return (e instanceof ShipEntity s && s.isWild()) || (e instanceof Aircraft a && a.getHost() != null && a.getHost().isWild());
    }

    /** Crackling charge around her while the beam is ready. */
    private void beamChargeEffects(ServerLevel server) {
        if (!beamCharged || this.tickCount % 3 != 0) {
            return;
        }
        double h = this.getBbHeight();
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(0.5), this.getZ(), 6, 0.5, h * 0.4, 0.5, 0.1);
        server.sendParticles(new net.minecraft.core.particles.DustParticleOptions(0xFF6FA8, 1.0F),
                this.getX(), this.getY(0.6), this.getZ(), 4, 0.6, h * 0.3, 0.6, 0);
        if (getTarget() == null && this.tickCount % 600 == 0) {
            beamCharged = false; // let it dissipate when the fight is long over
        }
    }

    // ------------------------------------------------------------------ original tool items

    /** Owner Paper signed by you and the new owner: she changes hands (the new owner must be online). */
    private InteractionResult useOwnerPaper(Player player, ItemStack held) {
        if (!(this.level() instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        java.util.UUID from = com.deathbelow.shincolle.item.OwnerPaperItem.signer(held, "From");
        java.util.UUID to = com.deathbelow.shincolle.item.OwnerPaperItem.signer(held, "To");
        if (from == null || to == null || !from.equals(player.getUUID())) {
            say(player, Component.translatable("message.shincolle.owner_paper.unsigned"));
            return InteractionResult.FAIL;
        }
        ServerPlayer newOwner = server.getServer().getPlayerList().getPlayer(to);
        if (newOwner == null) {
            say(player, Component.translatable("message.shincolle.owner_paper.offline",
                    com.deathbelow.shincolle.item.OwnerPaperItem.signerName(held, "To")));
            return InteractionResult.FAIL;
        }
        leaveFleet();
        recordForOwner("removed");
        this.setOrderedToSit(true);
        this.tame(newOwner);
        recordForOwner("");
        held.shrink(1);
        Component msg = Component.translatable("message.shincolle.owner_paper.given", getDisplayName(), newOwner.getDisplayName());
        player.sendSystemMessage(msg);
        newOwner.sendSystemMessage(msg);
        return InteractionResult.SUCCESS_SERVER;
    }

    /** Training Book: +5..10 levels (up to her level cap). */
    private InteractionResult useTrainingBook(Player player, ItemStack held) {
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (getShipLevel() >= levelCap()) {
            say(player, Component.translatable("message.shincolle.training.capped", getDisplayName(), levelCap()));
            return InteractionResult.FAIL;
        }
        int level = Math.min(levelCap(), getShipLevel() + 5 + this.random.nextInt(6));
        setShipLevel(level);
        this.entityData.set(DATA_XP, 0);
        this.setHealth(this.getMaxHealth());
        this.playSound(ModSounds.LEVEL_UP.get(), 1.0F, 1.0F);
        emote(com.deathbelow.shincolle.ModParticles.NOTE, true);
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        say(player, Component.translatable("message.shincolle.level_up", getDisplayName(), level));
        return InteractionResult.SUCCESS_SERVER;
    }

    /** Toy Airplane: carriers get planes back (and everyone a little morale). XP Grudge: 100 XP and a grudge's worth of fuel. */
    private InteractionResult useTreatItem(Player player, ItemStack held) {
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (held.getItem() == ModItems.TOY_AIRPLANE.get()) {
            if (stats().carrier()) {
                this.entityData.set(DATA_AIR_F, Math.min(maxFighters(), getFightersReady() + 1 + this.random.nextInt(3)));
                this.entityData.set(DATA_AIR_B, Math.min(maxBombers(), getBombersReady() + 1 + this.random.nextInt(3)));
            }
            addMorale(150);
            emote(com.deathbelow.shincolle.ModParticles.NOTE, true);
        } else {
            addXp(100);
            this.entityData.set(DATA_FUEL, getFuel() + FUEL_PER_GRUDGE);
            emote(com.deathbelow.shincolle.ModParticles.HEART, true);
        }
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    /** Mobs the owner told the ships to leave alone (Target Wrench). */
    private boolean ownerIgnores(LivingEntity target) {
        return this.getOwner() instanceof Player p
                && p.getData(com.deathbelow.shincolle.ModAttachments.IGNORED_TARGETS)
                        .contains(EntityType.getKey(target.getType()).toString());
    }

    // ------------------------------------------------------------------ married aura, on-hit effects, night combat

    /** What a married ship gives: an effect to her owner (within 32 blocks) or to your ships within 16 blocks. */
    public record MarriageBuff(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, boolean toOwner,
                               int duration, int levelsPerAmplifier, int extraAmplifier) {}

    /** Original married effects per ship; null for none. */
    public MarriageBuff marriageBuff() {
        return null;
    }

    private void marriageAura() {
        MarriageBuff b = marriageBuff();
        if (b == null) {
            return;
        }
        int lv = getShipLevel();
        int amp = (b.levelsPerAmplifier() > 0 ? lv / b.levelsPerAmplifier() : 0) + b.extraAmplifier();
        int dur = Math.max(160, b.duration() + lv); // longer than the 128-tick refresh, so it never flickers off
        if (b.toOwner()) {
            if (this.getOwner() instanceof Player p && p.distanceToSqr(this) < 32 * 32) {
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(b.effect(), dur, amp, true, false));
            }
        } else {
            for (ShipEntity s : this.level().getEntitiesOfClass(ShipEntity.class, this.getBoundingBox().inflate(16),
                    s -> s.isAlive() && s.isTame() && this.getOwner() != null && s.isOwnedBy(this.getOwner()))) {
                s.addEffect(new net.minecraft.world.effect.MobEffectInstance(b.effect(), dur, amp, true, false));
            }
        }
    }

    /** After her attack hurts something: ship specials (Kirishima blinds) and flares (light the target up at night). */
    protected void onHitEffects(LivingEntity victim) {
        if (hasFlare && inTheDark(victim)) {
            victim.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 100, 0));
        }
    }

    protected static boolean inTheDark(LivingEntity e) {
        return e.level().getMaxLocalRawBrightness(e.blockPosition()) < 8;
    }

    /** Light guns don't fire through her own side. */
    private boolean friendInLineOfFire(LivingEntity target) {
        Vec3 from = this.getEyePosition();
        Vec3 to = target.getBoundingBox().getCenter();
        Vec3 d = to.subtract(from);
        double len = d.length();
        if (len < 1.0) {
            return false;
        }
        Vec3 dir = d.scale(1.0 / len);
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(from, to).inflate(1.0),
                e -> e != this && e != target && e.isAlive() && isFriendlyTo(e))) {
            Vec3 p = e.getBoundingBox().getCenter();
            double t = p.subtract(from).dot(dir);
            if (t > 0.5 && t < len - 0.5 && from.add(dir.scale(t)).distanceTo(p) < e.getBbWidth() * 0.5 + 0.3) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ boss sizes

    private net.minecraft.server.level.ServerBossEvent bossBar;

    public int getSize() {
        return this.entityData.get(DATA_SIZE);
    }

    private static final Identifier SIZE_ID = Identifier.fromNamespaceAndPath(com.deathbelow.shincolle.ShinColle.MOD_ID, "boss_size");

    /** Bigger abyssals: 2x/3x/4x the size, much more HP, harder hits; sizes 2 and 3 get a boss bar. */
    public void setSize(int size) {
        size = Mth.clamp(size, 0, 3);
        this.entityData.set(DATA_SIZE, size);
        setEquipModifierById(Attributes.SCALE, SIZE_ID, size);
        AttributeInstance hp = this.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.addOrReplacePermanentModifier(new AttributeModifier(SIZE_ID, size * 2.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        AttributeInstance dmg = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) {
            dmg.addOrReplacePermanentModifier(new AttributeModifier(SIZE_ID, size * 0.75, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        this.setHealth(this.getMaxHealth());
        if (size >= 2 && bossBar == null && !this.level().isClientSide()) {
            bossBar = new net.minecraft.server.level.ServerBossEvent(this.getUUID(), this.getDisplayName(),
                    size == 3 ? net.minecraft.world.BossEvent.BossBarColor.RED : net.minecraft.world.BossEvent.BossBarColor.PURPLE,
                    net.minecraft.world.BossEvent.BossBarOverlay.NOTCHED_10);
            updateBossName();
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (bossBar != null) {
            bossBar.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (bossBar != null) {
            bossBar.removePlayer(player);
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        // Pumps Station: faster with level and with more pumps (every 40 ticks at Lv 1, 10 at Lv 150).
        if (this.tickCount % 20 == 0) {
            updateWorkState();
        }
        if (pumps > 0 && this.isTame() && this.tickCount % Math.max(5, (40 - getShipLevel() / 5) / pumps) == 0) {
            pump(level);
        }
        if (bossBar != null) {
            bossBar.setProgress(this.getHealth() / this.getMaxHealth());
        }
    }

    /**
     * Pumps Station: takes one fluid source from under her (3x3, down to 2 below) into an empty bucket or Ship Tank in her cargo.
     * Water with at least two source neighbours refills itself (like a vanilla infinite source), so open sea isn't drained;
     * lava is always taken.
     */
    private void pump(ServerLevel level) {
        BlockPos base = this.blockPosition();
        for (int dy = 0; dy >= -2; dy--) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = base.offset(dx, dy, dz);
                    net.minecraft.world.level.material.FluidState fs = level.getFluidState(p);
                    if (!fs.isSource()) {
                        continue;
                    }
                    net.minecraft.world.level.material.Fluid f = fs.getType();
                    boolean water = f.isSame(net.minecraft.world.level.material.Fluids.WATER);
                    boolean lava = f.isSame(net.minecraft.world.level.material.Fluids.LAVA);
                    if (!water && !lava) {
                        continue;
                    }
                    if (!storeFluid(water ? net.minecraft.world.level.material.Fluids.WATER : net.minecraft.world.level.material.Fluids.LAVA)) {
                        return; // nowhere to put it
                    }
                    if (lava || !infiniteWater(level, p)) {
                        level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                    }
                    level.playSound(null, p, lava ? net.minecraft.sounds.SoundEvents.BUCKET_FILL_LAVA : net.minecraft.sounds.SoundEvents.BUCKET_FILL,
                            net.minecraft.sounds.SoundSource.NEUTRAL, 0.4F, 1.2F);
                    return;
                }
            }
        }
    }

    private static boolean infiniteWater(ServerLevel level, BlockPos p) {
        int n = 0;
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            net.minecraft.world.level.material.FluidState o = level.getFluidState(p.relative(d));
            if (o.isSource() && o.getType().isSame(net.minecraft.world.level.material.Fluids.WATER)) {
                n++;
            }
        }
        return n >= 2;
    }

    /** Ship Tanks first, then an empty bucket (swapped for a filled one). */
    private boolean storeFluid(net.minecraft.world.level.material.Fluid fluid) {
        SimpleContainer cargo = getCargo();
        for (int i = 0; i < cargo.getContainerSize(); i++) {
            ItemStack s = cargo.getItem(i);
            if (com.deathbelow.shincolle.item.ShipTankItem.addBucket(s, fluid)) {
                cargo.setChanged();
                return true;
            }
        }
        ItemStack full = new ItemStack(fluid == net.minecraft.world.level.material.Fluids.LAVA ? Items.LAVA_BUCKET : Items.WATER_BUCKET);
        for (int i = 0; i < cargo.getContainerSize(); i++) {
            ItemStack s = cargo.getItem(i);
            if (s.is(Items.BUCKET)) {
                if (s.getCount() == 1) {
                    cargo.setItem(i, full);
                } else if (cargo.canAddItem(full)) {
                    s.shrink(1);
                    cargo.addItem(full);
                } else {
                    continue;
                }
                cargo.setChanged();
                return true;
            }
        }
        return false;
    }

    /** Bigger abyssals drop more, and bosses can drop their own spawn egg (like the boss Shimakaze). */
    private void dropBossLoot(ServerLevel level) {
        int size = getSize();
        if (size <= 0) {
            return;
        }
        net.minecraft.world.item.Item[] mats = {ModItems.GRUDGE.get(), ModItems.ABYSS_METAL.get(), ModItems.AMMO.get(), ModItems.POLYMETAL.get()};
        for (net.minecraft.world.item.Item m : mats) {
            this.spawnAtLocation(level, new ItemStack(m, size * (4 + this.random.nextInt(5))));
        }
        float eggChance = size == 1 ? 0.1F : size == 2 ? 0.5F : 1.0F;
        if (this.random.nextFloat() < eggChance) {
            net.minecraft.world.item.SpawnEggItem.byId(this.getType())
                    .ifPresent(egg -> this.spawnAtLocation(level, new ItemStack(egg)));
        }
    }

    // ------------------------------------------------------------------ the admiral's ship list

    /** Update (or with status "removed", delete) her entry in her owner's ship list. Owner must be online. */
    public void recordForOwner(String status) {
        if (!(this.getOwner() instanceof ServerPlayer owner)) {
            return;
        }
        java.util.Map<String, com.deathbelow.shincolle.ShipRecord> map =
                new java.util.HashMap<>(owner.getData(com.deathbelow.shincolle.ModAttachments.SHIPS));
        String key = this.getUUID().toString();
        if ("removed".equals(status)) {
            if (map.remove(key) == null) {
                return;
            }
        } else {
            map.put(key, new com.deathbelow.shincolle.ShipRecord(getDisplayName().getString(),
                    EntityType.getKey(getType()).toString(), getShipLevel(), Math.round(getHealth()), Math.round(getMaxHealth()),
                    getBlockX(), getBlockY(), getBlockZ(), this.level().dimension().identifier().toString(),
                    this.level().getGameTime(), status, getFleetName(), getSupplyFlags()));
        }
        owner.setData(com.deathbelow.shincolle.ModAttachments.SHIPS, java.util.Map.copyOf(map));
    }

    // ------------------------------------------------------------------ carriers

    public int getFightersReady() { return this.entityData.get(DATA_AIR_F); }
    public int getBombersReady() { return this.entityData.get(DATA_AIR_B); }

    /** Original: 8 + level/5 light and 4 + level/10 heavy planes; here fewer but each one counts more. */
    public int maxFighters() { return stats().carrier() ? 3 + getShipLevel() / 10 + extraFighters : 0; }
    public int maxBombers() { return stats().carrier() ? 2 + getShipLevel() / 20 + extraBombers : 0; }

    /** The plane models this carrier flies. Abyssal carriers: abyssal fighter and "takoyaki" bomber. */
    protected EntityType<? extends Aircraft> fighterType() { return ModEntities.AIRCRAFT_ABYSS.get(); }
    protected EntityType<? extends Aircraft> bomberType() { return ModEntities.AIRCRAFT_TAKOYAKI.get(); }

    /** Launch one plane at the target; false if none is ready. */
    /** Planes per launch: a bigger air wing (level, catapults, plane equipment) sends bigger waves. */
    private int waveSize(boolean bomber) {
        return Math.max(1, (bomber ? maxBombers() : maxFighters()) / 3);
    }

    private boolean launchAircraft(ServerLevel server, LivingEntity target, boolean bomber) {
        int ready = bomber ? getBombersReady() : getFightersReady();
        if (ready <= 0) {
            return false;
        }
        int n = Math.min(ready, waveSize(bomber));
        float dmg = bomber ? getHeavyDamage() : (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * damageMultiplier() * 0.8F;
        int sent = 0;
        for (int i = 0; i < n; i++) {
            Aircraft plane = (bomber ? bomberType() : fighterType()).create(server, EntitySpawnReason.MOB_SUMMONED);
            if (plane == null) {
                break;
            }
            plane.launch(this, target, dmg);
            if (i > 0) { // spread the wave out a little
                plane.setPos(plane.getX() + (this.random.nextDouble() - 0.5) * 2, plane.getY() + i * 0.4, plane.getZ() + (this.random.nextDouble() - 0.5) * 2);
            }
            server.addFreshEntity(plane);
            sent++;
        }
        if (sent == 0) {
            return false;
        }
        this.entityData.set(bomber ? DATA_AIR_B : DATA_AIR_F, ready - sent);
        this.playSound(net.minecraft.sounds.SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.8F, 0.8F + this.random.nextFloat() * 0.2F);
        return true;
    }

    /** Her planes still flying. */
    private int airborne(boolean bomber) {
        return this.level().getEntitiesOfClass(Aircraft.class, this.getBoundingBox().inflate(96.0),
                a -> a.getHost() == this && a.isBomber() == bomber).size();
    }

    /** A plane is back on deck. */
    public void landAircraft(boolean bomber) {
        if (bomber) {
            this.entityData.set(DATA_AIR_B, Math.min(maxBombers(), getBombersReady() + 1));
        } else {
            this.entityData.set(DATA_AIR_F, Math.min(maxFighters(), getFightersReady() + 1));
        }
    }

    /** Ticks until the next lost plane is replaced (shot-down planes are a real loss). */
    private int planeRecovery = 200;

    /**
     * Anti-air: a ship with anti-air gear turns her guns on enemy planes in range before anything else,
     * and any ship being strafed or bombed fires back at the planes.
     */
    private void engagePlanes() {
        if (isPassive() || !canFight() || (this.isTame() && !isOnsight() && getTarget() == null)) {
            return;
        }
        if (getTarget() instanceof Aircraft a && a.isAlive()) {
            return;
        }
        boolean aa = equipStats.antiAir() > 0;
        double range = aa ? getAttackRange() : 8.0;
        Aircraft nearest = null;
        double best = range * range;
        for (Aircraft a : this.level().getEntitiesOfClass(Aircraft.class, this.getBoundingBox().inflate(range),
                a -> a.isAlive() && !isFriendlyTo(a) && a.getHost() != null)) {
            double d = this.distanceToSqr(a);
            if (d < best && this.hasLineOfSight(a)) {
                best = d;
                nearest = a;
            }
        }
        if (nearest != null && (aa || getTarget() == null || nearest.getTargetEntity() == this)) {
            this.setTarget(nearest);
        }
    }

    /** Too many planes after losing gear: put the extras away. */
    private void clampAircraft() {
        if (getFightersReady() > maxFighters()) {
            this.entityData.set(DATA_AIR_F, maxFighters());
        }
        if (getBombersReady() > maxBombers()) {
            this.entityData.set(DATA_AIR_B, maxBombers());
        }
    }

    /** Lost planes are replaced over time (planes still in the air count toward her air wing). */
    private void restockAircraft() {
        if (getFightersReady() + airborne(false) < maxFighters()) {
            this.entityData.set(DATA_AIR_F, getFightersReady() + 1);
        }
        if (getBombersReady() + airborne(true) < maxBombers()) {
            this.entityData.set(DATA_AIR_B, getBombersReady() + 1);
        }
        if (getFightersReady() > maxFighters()) {
            this.entityData.set(DATA_AIR_F, maxFighters());
        }
        if (getBombersReady() > maxBombers()) {
            this.entityData.set(DATA_AIR_B, maxBombers());
        }
    }

    /** One trigger pull: 1 shot, or 2/3 from twin/triple mounts. */
    private int rollShots() {
        float r = this.random.nextFloat();
        if (r < tripleShot) {
            return 3;
        }
        return r < tripleShot + doubleShot ? 2 : 1;
    }

    /**
     * With torpedoes fitted, a ship on the water launches her heavy attack as torpedoes at targets on or in the water.
     */
    private boolean canLaunchTorpedoAt(LivingEntity target) {
        if (!(hasTorpedoes || isSubmarine()) || !onWater(this)) {
            return false;
        }
        return target.isInWater() || onWater(target);
    }

    public static boolean onWater(net.minecraft.world.entity.Entity e) {
        BlockPos p = e.blockPosition();
        return e.level().getFluidState(p).is(FluidTags.WATER) || e.level().getFluidState(p.below()).is(FluidTags.WATER);
    }

    public float getDoubleShotChance() { return doubleShot; }
    public float getTripleShotChance() { return tripleShot; }
    public boolean hasTorpedoes() { return hasTorpedoes; }

    /** Extra damage from equipment against this target (anti-air / anti-sub). */
    public float specialDamageAgainst(LivingEntity target) {
        if (target.isInWater() || (target instanceof ShipEntity s && s.isSubmerged())) {
            return equipStats.antiSub() * formation().antiSub();
        }
        return isAirborne(target) ? equipStats.antiAir() * formation().antiAir() : 0.0F;
    }

    /** Someone this ship must not hurt with splash damage: herself, her owner, her fleet-mates (or fellow abyssals). */
    public boolean isFriendlyTo(net.minecraft.world.entity.Entity e) {
        if (e == this) {
            return true;
        }
        if (e instanceof Aircraft plane) {
            ShipEntity h = plane.getHost();
            return h != null && (h == this || isFriendlyTo(h));
        }
        if (this.isWild()) {
            return e instanceof ShipEntity s && s.isWild();
        }
        LivingEntity owner = this.getOwner();
        if (owner != null && (e == owner || (e instanceof ShipEntity s && s.isTame() && s.isOwnedBy(owner))
                || (e instanceof net.minecraft.world.entity.TamableAnimal t && t.isOwnedBy(owner)))) {
            return true;
        }
        return false;
    }

    /** Flying: off the ground with at least two blocks of air below (bats, phantoms, ghasts, blazes in the air...). */
    private static boolean isAirborne(LivingEntity target) {
        if (target.onGround()) {
            return false;
        }
        BlockPos below = target.blockPosition().below();
        return target.level().getBlockState(below).isAir() && target.level().getBlockState(below.below()).isAir();
    }

    /**
     * Empty hand: claim an unowned ship; on your own ship, open her screen,
     * or sneak + right-click to make her sit/stand.
     */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof com.deathbelow.shincolle.item.CommandScepterItem) {
            return InteractionResult.PASS; // the scepter handles ships itself (add to / remove from the fleet)
        }
        if (!this.isTame() && !this.isWild() && ModItems.rationMorale(held) > 0) {
            // A fresh ship is won over with something sweet: whoever offers her a combat ration becomes her admiral.
            if (!this.level().isClientSide()) {
                this.tame(player);
                eat(ModItems.rationMorale(held));
                this.level().broadcastEntityEvent(this, (byte) 7); // heart particles
                emote(com.deathbelow.shincolle.ModParticles.HEART, true);
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (this.isTame() && this.isOwnedBy(player) && !this.isWild()) {
            if (held.getItem() == ModItems.MARRIAGE_RING.get()) {
                return useRing(player, held);
            }
            if (held.getItem() == ModItems.MODERNIZATION_KIT.get()) {
                return useModernKit(player, held);
            }
            if (held.getItem() == ModItems.KAITAI_HAMMER.get() && player.isShiftKeyDown()) {
                return useKaitaiHammer(player, held);
            }
            if (held.getItem() == ModItems.SHIP_CAPSULE.get() && !com.deathbelow.shincolle.item.ShipCapsuleItem.isFilled(held)) {
                return useCapsule(player, held);
            }
            if (held.getItem() == ModItems.OWNER_PAPER.get() && player.isShiftKeyDown()) {
                return useOwnerPaper(player, held);
            }
            if (held.getItem() == ModItems.TRAINING_BOOK.get()) {
                return useTrainingBook(player, held);
            }
            if (held.getItem() == ModItems.TOY_AIRPLANE.get() || held.getItem() == ModItems.XP_GRUDGE.get()) {
                return useTreatItem(player, held);
            }
            if (held.getItem() == ModItems.TARGET_WRENCH.get()) {
                return InteractionResult.PASS;
            }
        }
        int foodValue = foodMorale(held);
        if (foodValue != 0 && this.isTame() && this.isOwnedBy(player) && !player.isShiftKeyDown()) {
            if (foodValue < 0) {
                // Raw, rotten, poisonous or mysterious: she won't touch it.
                emote(com.deathbelow.shincolle.ModParticles.ANGER, true);
                if (this.level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.ANGRY_VILLAGER, this.getX(), this.getY(1.0) + 0.2, this.getZ(), 1, 0, 0, 0, 0);
                }
                return InteractionResult.SUCCESS;
            }
            if (getMorale() >= MORALE_LEVELS[3]) {
                emote(com.deathbelow.shincolle.ModParticles.QUESTION, false);
                return InteractionResult.PASS; // already excited: not hungry
            }
            if (!this.level().isClientSide()) {
                eat(foodValue);
                if (foodValue >= 300) {
                    addAffection(1); // treats (and golden food) bring you closer
                    emote(com.deathbelow.shincolle.ModParticles.HEART, true);
                } else {
                    emote(com.deathbelow.shincolle.ModParticles.NOTE, true);
                }
                if (!player.getAbilities().instabuild) {
                    ItemStack leftover = leftoverOf(held);
                    held.shrink(1);
                    if (!leftover.isEmpty() && !player.getInventory().add(leftover)) {
                        this.spawnAtLocation((ServerLevel) this.level(), leftover);
                    }
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (held.getItem() == ModItems.REPAIR_BUCKET.get() && this.isTame() && this.isOwnedBy(player)
                && this.getHealth() < this.getMaxHealth()) {
            if (!this.level().isClientSide()) {
                repairWithBucket();
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                    ItemStack bucket = new ItemStack(net.minecraft.world.item.Items.BUCKET);
                    if (!player.getInventory().add(bucket)) {
                        this.spawnAtLocation((ServerLevel) this.level(), bucket);
                    }
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (!held.isEmpty() && this.isTame() && this.isOwnedBy(player) && isSupplyItem(held)) {
            if (!this.level().isClientSide()) {
                int count = player.isShiftKeyDown() ? held.getCount() : 1;
                int loaded = loadSupplies(held, count);
                if (!player.getAbilities().instabuild) {
                    held.shrink(loaded);
                }
                if (loaded > 0) {
                    this.playSound(ModSounds.FIRE_LIGHT.get(), 0.3F, 1.6F);
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (hand != InteractionHand.MAIN_HAND || !held.isEmpty() || this.isWild()) {
            return super.mobInteract(player, hand);
        }
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!this.isTame()) {
            emote(com.deathbelow.shincolle.ModParticles.QUESTION, false);
            com.deathbelow.shincolle.item.Msg.bar(player, Component.translatable("message.shincolle.ship.untamed", getDisplayName()));
        } else if (this.isOwnedBy(player)) {
            if (player.isShiftKeyDown()) {
                toggleSitting();
            } else if (getViewer() != null && getViewer() != player) {
                if (player instanceof ServerPlayer sp) {
                    sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket(
                            Component.translatable("message.shincolle.ship.busy", getDisplayName(), getViewer().getDisplayName())));
                }
            } else {
                openScreen(player);
            }
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    private void openScreen(Player player) {
        player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new ShipMenu(id, inv, this), this.getDisplayName()),
                buf -> buf.writeVarInt(this.getId()));
    }

    public void toggleSitting() {
        this.setOrderedToSit(!this.isOrderedToSit());
        this.getNavigation().stop();
        this.setTarget(null);
    }

    public boolean isPassive() {
        return this.entityData.get(DATA_PASSIVE);
    }

    /** Passive ships never pick fights, even when attacked. */
    public void setPassive(boolean passive) {
        this.entityData.set(DATA_PASSIVE, passive);
        if (passive) {
            this.setTarget(null);
        }
    }

    // ------------------------------------------------------------------ ammo / fuel

    public int getKills() {
        return this.entityData.get(DATA_KILLS);
    }

    public int getAmmo() {
        return this.entityData.get(DATA_AMMO);
    }

    public int getHeavyAmmo() {
        return this.entityData.get(DATA_HEAVY_AMMO);
    }

    public int getFuel() {
        return this.entityData.get(DATA_FUEL);
    }

    public boolean usesLightGuns() { return this.entityData.get(DATA_USE_LIGHT); }
    public void setUseLightGuns(boolean v) { this.entityData.set(DATA_USE_LIGHT, v); }
    public boolean usesHeavyGuns() { return this.entityData.get(DATA_USE_HEAVY); }
    public void setUseHeavyGuns(boolean v) { this.entityData.set(DATA_USE_HEAVY, v); }

    /** Fire while sitting (turret mode). */
    public boolean isTurretMode() { return this.entityData.get(DATA_TURRET); }
    public void setTurretMode(boolean v) { this.entityData.set(DATA_TURRET, v); }

    public boolean canUseLight() {
        return usesLightGuns() && (!usesSupplies() || getAmmo() > 0);
    }

    public boolean canUseHeavy() {
        return usesHeavyGuns() && (!usesSupplies() || getHeavyAmmo() > 0);
    }

    /** Wild abyssals have unlimited supplies; owned ships use ammo and fuel. */
    public boolean usesSupplies() {
        return !this.isWild(); // a fresh, unclaimed ship from an egg has no grudge either: she lies there until supplied
    }

    public boolean hasFuel() {
        return !usesSupplies() || getFuel() > 0;
    }

    public boolean canFight() {
        return (canUseLight() || canUseHeavy()) && hasFuel();
    }

    /** Out of fuel: dead in the water. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || !hasFuel();
    }

    // ------------------------------------------------------------------ morale

    public int getMorale() {
        return this.entityData.get(DATA_MORALE);
    }

    public void addMorale(int delta) {
        if (this.isTame() && !this.isWild()) {
            this.entityData.set(DATA_MORALE, Mth.clamp(getMorale() + delta, 0, MORALE_MAX));
        }
    }

    /** 0 exhausted, 1 tired, 2 normal, 3 happy, 4 excited. Wild ships are always normal. */
    public int getMoraleLevel() {
        if (!this.isTame() || this.isWild()) {
            return 2;
        }
        int m = getMorale(), lv = 0;
        while (lv < MORALE_LEVELS.length && m > MORALE_LEVELS[lv]) {
            lv++;
        }
        return lv;
    }

    /** Damage multiplier from morale and formation. */
    public float damageMultiplier() {
        return MORALE_DAMAGE[getMoraleLevel()] * formation().damage();
    }

    // ------------------------------------------------------------------ fleet orders

    public int getFormationId() {
        return this.entityData.get(DATA_FORMATION);
    }

    public Formation formation() {
        return Formation.get(getFormationId());
    }

    public boolean inFormation() {
        return getFormationId() > 0 && formationSlot >= 0;
    }

    /** Set by the Command Scepter: formation (0 = none) and this ship's place in it. */
    public void setFormation(int formation, int slot) {
        this.entityData.set(DATA_FORMATION, formation);
        this.formationSlot = slot; // her place in the fleet, kept without a formation too (patrol order, crane turns)
    }

    /** Her place in the fleet (0 = the first ship added), or -1. */
    public int getFleetSlot() {
        return inFleet() ? formationSlot : -1;
    }

    // ---- fleet patrol: the first ship leads along the waypoints, the others keep to her ----

    /** Small talk (ShipGoals.SmallTalk): who is talking to her right now, and when she may start a chat herself. */
    public ShipEntity chatPartner;
    public int chatSince;
    public int nextTalk = 400;

    private ShipEntity patrolLeader;
    private int leaderCheck;

    /**
     * The fleet-mate leading this patrol (the loaded one with the lowest fleet slot, within 48 blocks), or null when
     * she leads herself (or isn't patrolling in a fleet).
     */
    public ShipEntity patrolLeader() {
        if (!inFleet() || guardPos == null || getFleetSlot() < 0) {
            return null;
        }
        if (this.tickCount >= leaderCheck || (patrolLeader != null && (!patrolLeader.isAlive() || !getFleetId().equals(patrolLeader.getFleetId())))) {
            leaderCheck = this.tickCount + 20;
            ShipEntity best = null;
            for (ShipEntity s : this.level().getEntitiesOfClass(ShipEntity.class, this.getBoundingBox().inflate(48),
                    s -> s != this && s.isAlive() && getFleetId().equals(s.getFleetId()) && s.getFleetSlot() >= 0
                            && s.getFleetSlot() < getFleetSlot() && s.getGuardPos() != null && !s.isOrderedToSit())) {
                if (best == null || s.getFleetSlot() < best.getFleetSlot()) {
                    best = s;
                }
            }
            patrolLeader = best;
        }
        return patrolLeader;
    }

    /** Ticks her owner has been away (more than 24 blocks); a long absence gets a welcome when they come back. */
    private int ownerAway;

    private void greetOwner() {
        if (!(this.getOwner() instanceof Player p) || p.level() != this.level()) {
            ownerAway += 20;
            return;
        }
        double d = this.distanceToSqr(p);
        if (d > 24 * 24) {
            ownerAway += 20;
        } else if (d < 8 * 8) {
            if (ownerAway >= 2400 && this.getTarget() == null && hasFuel() && this.tickCount > 200) {
                emote(com.deathbelow.shincolle.ModParticles.EXCLAIM, true);
                if (stats().voiced()) {
                    voice(ModSounds.IDLE.get(), 0.8F, 1.1F);
                }
                nextTalk = this.tickCount + 40 + this.random.nextInt(40); // then come say hi
            }
            ownerAway = 0;
        }
    }

    /** Keeping to a fleet leader on patrol (rather than to her owner or a guard point). */
    public boolean followsLeader() {
        return patrolLeader() != null;
    }

    /** Can a ship stand at this spot (open space, ground or water within 2 below)? */
    private boolean standable(net.minecraft.world.phys.Vec3 at) {
        BlockPos p = BlockPos.containing(at);
        for (int dy = 1; dy >= -1; dy--) {
            BlockPos q = p.above(dy);
            if (this.level().getBlockState(q).isCollisionShapeFullBlock(this.level(), q)) {
                continue;
            }
            if (this.level().getBlockState(q.above()).isCollisionShapeFullBlock(this.level(), q.above())) {
                continue;
            }
            for (int d = 1; d <= 3; d++) {
                BlockPos b = q.below(d);
                if (!this.level().getBlockState(b).getCollisionShape(this.level(), b).isEmpty() || !this.level().getFluidState(b).isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    public String getFleetId() {
        return this.entityData.get(DATA_FLEET_ID);
    }

    public String getFleetName() {
        return this.entityData.get(DATA_FLEET_NAME);
    }

    public boolean inFleet() {
        return !getFleetId().isEmpty();
    }

    public void setFleet(String id, String name) {
        this.entityData.set(DATA_FLEET_ID, id);
        this.entityData.set(DATA_FLEET_NAME, name);
    }

    /** Leave her fleet: no formation, no guard order; she follows you again. */
    /** The one player who has her screen open (only one at a time); she stands still and faces them. */
    private Player viewer;

    public void addViewer(Player player) {
        if (!level().isClientSide()) {
            viewer = player;
        }
    }

    public void removeViewer(Player player) {
        if (viewer == player) {
            viewer = null;
        }
    }

    /** The player who has her screen open, or null. */
    public Player getViewer() {
        if (viewer != null && (!viewer.isAlive() || viewer.isRemoved() || viewer.level() != level()
                || !(viewer.containerMenu instanceof com.deathbelow.shincolle.menu.ShipMenu m && m.getShip() == this))) {
            viewer = null;
        }
        return viewer;
    }

    public void leaveFleet() {
        setFleet("", "");
        setFormation(0, -1);
        setGuard(null, 0);
    }

    public BlockPos getGuardPos() {
        return guardPos;
    }

    private BlockPos waitingAt;
    private int waitStart;

    /** Guarding at a Waypoint: when she reaches her place, move on to the waypoint it leads to. */
    private void followPatrol() {
        if (patrolLeader() != null || hasSite()) {
            return; // the leader decides when the fleet moves on
        }
        if (guardPos == null || !(this.level().getBlockEntity(guardPos) instanceof com.deathbelow.shincolle.block.WaypointBlockEntity wp)
                || wp.getNext() == null) {
            return;
        }
        net.minecraft.world.phys.Vec3 at = stationPoint();
        // Close enough: in formation she goes right to her spot; alone she stops at her follow distance.
        double reach = inFormation() ? 3.0 : getFollowMin() + 2.0;
        if (at == null || this.distanceToSqr(at.x, this.getY(), at.z) > reach * reach) {
            return;
        }
        // A waypoint with a Crane: stop at least 5 seconds, and until the crane is done with her (at most a minute).
        if (wp.getCrane() != null && this.level().getBlockEntity(wp.getCrane()) instanceof com.deathbelow.shincolle.block.CraneBlockEntity crane) {
            if (!guardPos.equals(waitingAt)) {
                waitingAt = guardPos;
                waitStart = this.tickCount;
                return;
            }
            int waited = this.tickCount - waitStart;
            if (waited < 100 || (fleetAtCrane(crane) && waited < 1200 + 400 * fleetSize())) {
                return;
            }
        }
        waitingAt = null;
        BlockPos next = wp.getNext();
        float yaw = (float) (Math.atan2(-(next.getX() - guardPos.getX()), next.getZ() - guardPos.getZ()) * 180 / Math.PI);
        this.guardPos = next;
        this.guardYaw = yaw;
    }

    /** She or a fleet-mate following her is still being served by this crane. */
    private boolean fleetAtCrane(com.deathbelow.shincolle.block.CraneBlockEntity crane) {
        if (crane.isServing(this)) {
            return true;
        }
        if (!inFleet()) {
            return false;
        }
        for (ShipEntity s : this.level().getEntitiesOfClass(ShipEntity.class, this.getBoundingBox().inflate(24),
                s -> s != this && getFleetId().equals(s.getFleetId()) && s.patrolLeader() == this)) {
            if (crane.isServing(s) || s.distanceToSqr(this) > 8 * 8) {
                return true; // being served, or still on her way in
            }
        }
        return false;
    }

    private int fleetSize() {
        return inFleet() ? this.level().getEntitiesOfClass(ShipEntity.class, this.getBoundingBox().inflate(24),
                s -> getFleetId().equals(s.getFleetId())).size() : 1;
    }

    /** Guard a spot (null = follow the owner again). */
    public void setGuard(BlockPos pos, float yaw) {
        this.guardPos = pos;
        this.guardYaw = yaw;
        if (pos != null) {
            this.setOrderedToSit(false);
            this.setInSittingPose(false);
        }
    }

    /**
     * Where she should be: her place in the formation around the anchor (you, or her guard point),
     * or just the anchor when not in formation. Null without an owner or guard point.
     */
    public net.minecraft.world.phys.Vec3 stationPoint() {
        net.minecraft.world.phys.Vec3 anchor;
        float yaw;
        ShipEntity lead = patrolLeader();
        if (lead != null) {
            // Patrolling in a fleet: keep to the leader, not to the waypoints.
            this.guardPos = lead.getGuardPos();
            this.guardYaw = lead.guardYaw;
            if (lead.waitingAt != null && lead.waitingAt.equals(lead.getGuardPos())) {
                // She is stopped at a crane: gather at the waypoint so the crane reaches everyone.
                return net.minecraft.world.phys.Vec3.atBottomCenterOf(lead.getGuardPos());
            }
            if (!inFormation()) {
                return lead.position(); // in line behind her, at the follow distance
            }
            double[][] slots = formation().slots();
            double[] o = slots[Math.min(formationSlot, slots.length - 1)];
            double[] l = slots[Math.min(Math.max(lead.formationSlot, 0), slots.length - 1)];
            double rad = lead.getYRot() * Mth.DEG_TO_RAD;
            double fx = -Math.sin(rad), fz = Math.cos(rad);
            double rx = -Math.cos(rad), rz = -Math.sin(rad);
            double dx = o[0] - l[0], dz = o[1] - l[1];
            net.minecraft.world.phys.Vec3 spot = lead.position().add(rx * dx + fx * dz, 0, rz * dx + fz * dz);
            // A narrow path: no room for her place in the formation, so fall in behind the leader instead.
            return standable(spot) ? spot : lead.position();
        }
        if (guardPos != null) {
            anchor = net.minecraft.world.phys.Vec3.atBottomCenterOf(guardPos);
            yaw = guardYaw;
        } else if (this.getOwner() != null) {
            anchor = this.getOwner().position();
            yaw = this.getOwner().getYRot();
        } else {
            return null;
        }
        if (!inFormation()) {
            return anchor;
        }
        double[][] slots = formation().slots();
        double[] o = slots[Math.min(formationSlot, slots.length - 1)];
        double rad = yaw * Mth.DEG_TO_RAD;
        double fx = -Math.sin(rad), fz = Math.cos(rad);   // forward
        double rx = -Math.cos(rad), rz = -Math.sin(rad);  // right
        return anchor.add(rx * o[0] + fx * o[1], 0, rz * o[0] + fz * o[1]);
    }

    private void applyMoraleSpeed() {
        appliedMoraleLevel = getMoraleLevel();
        setEquipModifierById(Attributes.MOVEMENT_SPEED, MORALE_SPEED_ID, MORALE_SPEED[appliedMoraleLevel]);
    }

    private void setEquipModifierById(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                      Identifier id, double value) {
        AttributeInstance inst = this.getAttribute(attribute);
        if (inst != null) {
            inst.addOrReplacePermanentModifier(new AttributeModifier(id, value, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    /**
     * Every 256 ticks (original): resting out of combat brings morale back toward normal (+40), very high
     * morale settles (-10); fighting wears it down (-5 to -11 depending on level); travel costs a little.
     * Out of fuel: morale drops to 0.
     */
    private void updateMorale() {
        if (!hasFuel()) {
            this.entityData.set(DATA_MORALE, 0);
            return;
        }
        int m = getMorale();
        boolean inCombat = this.getTarget() != null || this.tickCount - this.getLastHurtByMobTimestamp() < 200;
        if (!inCombat) {
            if (m < MORALE_LEVELS[1] + 1000) {
                addMorale(40);
            } else if (m > MORALE_LEVELS[2]) {
                addMorale(-10);
            }
        } else {
            int lv = getMoraleLevel();
            addMorale(lv <= 0 ? -11 : lv == 1 ? -7 : lv == 2 ? -5 : -11);
        }
        double dx = this.getX() - lastMoraleX, dz = this.getZ() - lastMoraleZ;
        if (lastMoraleX != 0 || lastMoraleZ != 0) {
            int moved = (int) (Math.sqrt(dx * dx + dz * dz) * 0.5);
            if (moved > 0) {
                addMorale(-Math.min(moved, 50));
            }
        }
        lastMoraleX = this.getX();
        lastMoraleZ = this.getZ();
    }

    // What she'll eat by hand, and how much it cheers her up. Combat Rations matter most; treats a fair bit;
    // ordinary cooked food and soups only a little. Raw, rotten, poisonous or mysterious food is refused.
    private static final int FOOD_PLAIN = 60, FOOD_TREAT = 300, FOOD_GOLDEN = 800;

    /** Morale from feeding this stack: > 0 accepted, -1 refused, 0 not food. */
    public static int foodMorale(ItemStack stack) {
        int ration = ModItems.rationMorale(stack);
        if (ration > 0) {
            return ration;
        }
        net.minecraft.world.item.Item i = stack.getItem();
        if (i == Items.ENCHANTED_GOLDEN_APPLE || i == Items.GOLDEN_APPLE || i == Items.GOLDEN_CARROT) {
            return FOOD_GOLDEN;
        }
        if (i == Items.CAKE || i == Items.PUMPKIN_PIE || i == Items.COOKIE || i == Items.HONEY_BOTTLE || i == Items.MILK_BUCKET) {
            return FOOD_TREAT;
        }
        if (i == Items.BEEF || i == Items.PORKCHOP || i == Items.CHICKEN || i == Items.MUTTON || i == Items.RABBIT
                || i == Items.COD || i == Items.SALMON || i == Items.TROPICAL_FISH || i == Items.PUFFERFISH
                || i == Items.POTATO || i == Items.POISONOUS_POTATO || i == Items.ROTTEN_FLESH || i == Items.SPIDER_EYE
                || i == Items.SUSPICIOUS_STEW || i == Items.CHORUS_FRUIT) {
            return -1;
        }
        return stack.has(net.minecraft.core.component.DataComponents.FOOD) ? FOOD_PLAIN : 0;
    }

    /** Bowl, bottle or bucket left after she eats/drinks it. */
    private static ItemStack leftoverOf(ItemStack stack) {
        if (stack.getItem() == Items.MILK_BUCKET) {
            return new ItemStack(Items.BUCKET);
        }
        if (stack.getItem() == Items.HONEY_BOTTLE) {
            return new ItemStack(Items.GLASS_BOTTLE);
        }
        if (stack.getItem() == Items.MUSHROOM_STEW || stack.getItem() == Items.BEETROOT_SOUP || stack.getItem() == Items.RABBIT_STEW) {
            return new ItemStack(Items.BOWL);
        }
        return ItemStack.EMPTY;
    }

    /** Morale is tired or worse: eat a Combat Ration from her cargo. */
    private void autoRation() {
        if (getMorale() > MORALE_LEVELS[1]) {
            return;
        }
        for (int i = 0; i < cargo.getContainerSize(); i++) {
            int value = com.deathbelow.shincolle.ModItems.rationMorale(cargo.getItem(i));
            if (value > 0) {
                cargo.removeItem(i, 1);
                eat(value);
                return;
            }
        }
    }

    private void eat(int morale) {
        addMorale(morale);
        this.playSound(net.minecraft.sounds.SoundEvents.GENERIC_EAT.value(), 0.8F, 1.0F);
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY(1.0), this.getZ(), 6, 0.3, 0.2, 0.3, 0.0);
        }
    }

    /** The Grudge of Abyssal Goddess in her cargo saves her once from sinking. */
    private boolean useRepairGoddess(ServerLevel level) {
        for (int i = 0; i < cargo.getContainerSize(); i++) {
            if (cargo.getItem(i).getItem() == ModItems.REPAIR_GODDESS.get()) {
                cargo.removeItem(i, 1);
                this.setHealth(this.getMaxHealth());
                level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, this.getX(), this.getY(0.5), this.getZ(), 40, 0.4, 0.6, 0.4, 0.3);
                this.playSound(net.minecraft.sounds.SoundEvents.TOTEM_USE, 1.0F, 1.0F);
                if (this.getOwner() instanceof ServerPlayer owner) {
                    owner.sendSystemMessage(Component.translatable("message.shincolle.goddess", this.getDisplayName())
                            .withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
                }
                return true;
            }
        }
        return false;
    }

    /** Health recovery multiplier: 1 + equipment bonuses (anti-torpedo bulges, belt armor...). */
    public float getRegenMultiplier() {
        return 1.0F + regenBonus;
    }

    /** Repair Bucket: heals 8% of max HP + 15 (original). */
    public static final float BUCKET_HEAL_SHARE = 0.08F, BUCKET_HEAL_FLAT = 15.0F;

    private void repairWithBucket() {
        this.heal(this.getMaxHealth() * BUCKET_HEAL_SHARE + BUCKET_HEAL_FLAT);
        this.playSound(net.minecraft.sounds.SoundEvents.GENERIC_DRINK.value(), 0.8F, 1.0F);
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HEART, this.getX(), this.getY(1.0), this.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
        }
    }

    /** Badly hurt (missing more than 10% + 5 HP): drink a Repair Bucket from her own cargo. */
    private void autoRepair() {
        if (this.getMaxHealth() - this.getHealth() <= this.getMaxHealth() * 0.1F + 5.0F) {
            return;
        }
        for (int i = 0; i < cargo.getContainerSize(); i++) {
            if (cargo.getItem(i).getItem() == ModItems.REPAIR_BUCKET.get()) {
                cargo.removeItem(i, 1);
                repairWithBucket();
                ItemStack rest = cargo.addItem(new ItemStack(net.minecraft.world.item.Items.BUCKET));
                if (!rest.isEmpty()) {
                    this.spawnAtLocation((ServerLevel) this.level(), rest);
                }
                return;
            }
        }
    }

    /** Her reserve: a crane unloading her cargo leaves these with her. */
    public static boolean isReserveItem(ItemStack stack) {
        return stack.getItem() == ModItems.AMMO.get() || stack.getItem() == ModItems.HEAVY_AMMO.get()
                || stack.getItem() == ModItems.GRUDGE.get() || ModItems.rationMorale(stack) > 0;
    }

    private boolean isSupplyItem(ItemStack stack) {
        return stack.getItem() == ModItems.AMMO.get() || stack.getItem() == ModItems.HEAVY_AMMO.get()
                || stack.getItem() == ModItems.GRUDGE.get();
    }

    /** Loads up to {@code count} items from the stack; returns how many were used. */
    private int loadSupplies(ItemStack stack, int count) {
        if (stack.getItem() == ModItems.GRUDGE.get()) {
            this.entityData.set(DATA_FUEL, getFuel() + count * FUEL_PER_GRUDGE);
            return count;
        }
        if (stack.getItem() == ModItems.AMMO.get()) {
            this.entityData.set(DATA_AMMO, getAmmo() + count * SHOTS_PER_AMMO);
            return count;
        }
        if (stack.getItem() == ModItems.HEAVY_AMMO.get()) {
            this.entityData.set(DATA_HEAVY_AMMO, getHeavyAmmo() + count * SHOTS_PER_HEAVY_AMMO);
            return count;
        }
        return 0;
    }

    /** Running low? Take one ammo / one Grudge from her own cargo. */
    private void restockFromCargo() {
        for (int i = 0; i < cargo.getContainerSize(); i++) {
            ItemStack stack = cargo.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            boolean needAmmo = (getAmmo() < SHOTS_PER_AMMO && stack.getItem() == ModItems.AMMO.get())
                    || (getHeavyAmmo() < SHOTS_PER_HEAVY_AMMO && stack.getItem() == ModItems.HEAVY_AMMO.get());
            boolean needFuel = getFuel() < 20 * 60 && stack.getItem() == ModItems.GRUDGE.get();
            if (needAmmo || needFuel) {
                loadSupplies(stack, 1);
                cargo.removeItem(i, 1);
            }
        }
    }

    // Supply state per slot: 0 = fine, 1 = low, 2 = out (counting what her cargo can restock). Shown on the
    // Admiral's Desk; no chat messages. She sighs (hurt sound) when one gets worse.
    private final int[] warned = new int[3];

    public int getSupplyFlags() {
        return this.entityData.get(DATA_SUPPLY);
    }

    private void checkSupplyWarnings() {
        if (!usesSupplies()) {
            return;
        }
        int flags = warn(0, usesLightGuns(), getAmmo(), SHOTS_PER_AMMO, ModItems.AMMO.get())
                | warn(1, usesHeavyGuns(), getHeavyAmmo(), SHOTS_PER_HEAVY_AMMO, ModItems.HEAVY_AMMO.get()) << 2
                | warn(2, true, getFuel(), 20 * 60, ModItems.GRUDGE.get()) << 4;
        int mood = getMoraleLevel();
        flags |= (mood == 0 ? 2 : mood == 1 ? 1 : 0) << 6;
        if (flags != getSupplyFlags()) {
            this.entityData.set(DATA_SUPPLY, flags);
        }
        if (getFuel() <= 0 && this.tickCount % 200 == 0) {
            emote(com.deathbelow.shincolle.ModParticles.DOTS, false); // exhausted
        }
    }

    /** False until her first supply check after loading: what she lacked before isn't news. */
    private boolean supplyChecked;

    private int warn(int slot, boolean inUse, int amount, int lowMark, net.minecraft.world.item.Item restock) {
        int level = !inUse ? 0 : amount <= 0 ? 2 : amount < lowMark ? 1 : 0;
        if (level > 0 && cargo.hasAnyMatching(st -> st.getItem() == restock)) {
            level = 0; // she will restock herself
        }
        if (level > warned[slot] && supplyChecked && this.isTame() && stats().voiced()) {
            voice(ModSounds.HURT.get(), 0.6F, 1.3F);
        }
        if (slot == 2) {
            supplyChecked = true;
        }
        warned[slot] = level;
        return level;
    }

    /** Admin refill (/shincolle ship ... refill): plenty of ammo and fuel, full morale. */
    public void refillSupplies() {
        this.entityData.set(DATA_AMMO, Math.max(getAmmo(), START_SHOTS_LIGHT * 10));
        this.entityData.set(DATA_HEAVY_AMMO, Math.max(getHeavyAmmo(), START_SHOTS_HEAVY * 10));
        this.entityData.set(DATA_FUEL, Math.max(getFuel(), START_FUEL * 10));
        this.entityData.set(DATA_MORALE, MORALE_MAX);
    }


    // ------------------------------------------------------------------ ship-screen settings

    public boolean isOnsight() { return this.entityData.get(DATA_ONSIGHT); }
    public void setOnsight(boolean v) { this.entityData.set(DATA_ONSIGHT, v); }
    public boolean isPickupEnabled() { return this.entityData.get(DATA_PICKUP); }
    public void setPickupEnabled(boolean v) { this.entityData.set(DATA_PICKUP, v); }
    public int getFleeHp() { return this.entityData.get(DATA_FLEE_HP); }
    public void setFleeHp(int v) { this.entityData.set(DATA_FLEE_HP, Mth.clamp(v, 0, FLEE_MAX)); }
    public int getFollowMin() { return this.entityData.get(DATA_FOLLOW_MIN); }
    public int getFollowMax() { return this.entityData.get(DATA_FOLLOW_MAX); }

    /** Keeps min < max: moving one pushes the other if needed. */
    public void setFollowMin(int v) {
        v = Mth.clamp(v, FOLLOW_MIN_LIMIT, FOLLOW_MAX_LIMIT - 1);
        this.entityData.set(DATA_FOLLOW_MIN, v);
        if (getFollowMax() <= v) this.entityData.set(DATA_FOLLOW_MAX, v + 1);
    }

    public void setFollowMax(int v) {
        v = Mth.clamp(v, FOLLOW_MIN_LIMIT + 1, FOLLOW_MAX_LIMIT);
        this.entityData.set(DATA_FOLLOW_MAX, v);
        if (getFollowMin() >= v) this.entityData.set(DATA_FOLLOW_MIN, v - 1);
    }

    /** Below the Flee HP% setting (owned ships only). */
    public boolean isFleeing() {
        return this.isTame() && getFleeHp() > 0 && this.getHealth() < this.getMaxHealth() * getFleeHp() / 100.0F;
    }

    /** Resupply button: top up ammo and fuel from the player's inventory. Returns items used. */
    public int resupplyFrom(Player player) {
        int used = 0;
        net.minecraft.world.entity.player.Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            while (!stack.isEmpty()) {
                boolean wantAmmo = (stack.getItem() == ModItems.AMMO.get() && getAmmo() < RESUPPLY_AMMO_ITEMS * SHOTS_PER_AMMO)
                        || (stack.getItem() == ModItems.HEAVY_AMMO.get() && getHeavyAmmo() < RESUPPLY_AMMO_ITEMS * SHOTS_PER_HEAVY_AMMO);
                boolean wantFuel = stack.getItem() == ModItems.GRUDGE.get() && getFuel() < RESUPPLY_FUEL;
                if (!wantAmmo && !wantFuel) {
                    break;
                }
                loadSupplies(stack, 1);
                stack.shrink(1);
                used++;
            }
        }
        if (used > 0) {
            this.playSound(ModSounds.FIRE_LIGHT.get(), 0.3F, 1.6F);
        }
        return used;
    }

    /** "Pick up items": take drops she touches into her cargo. */
    private void collectNearbyItems() {
        for (net.minecraft.world.entity.item.ItemEntity item : this.level().getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class, this.getBoundingBox().inflate(1.0),
                e -> e.isAlive() && !e.hasPickUpDelay())) {
            ItemStack rest = cargo.addItem(item.getItem().copy());
            if (rest.getCount() != item.getItem().getCount()) {
                this.take(item, item.getItem().getCount() - rest.getCount());
                if (rest.isEmpty()) {
                    item.discard();
                } else {
                    item.setItem(rest);
                }
            }
        }
    }

    public boolean isWild() {
        return this.entityData.get(DATA_WILD);
    }

    public void setWild(boolean wild) {
        this.entityData.set(DATA_WILD, wild);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData data) {
        if (reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION
                || reason == EntitySpawnReason.SPAWNER || reason == EntitySpawnReason.STRUCTURE) {
            setWild(true);
            // Rarely a bigger one: large 5%, boss 0.8%, huge boss 0.2%.
            float r = this.random.nextFloat();
            setSize(r < 0.002F ? 3 : r < 0.01F ? 2 : r < 0.06F ? 1 : 0);
        } else if (reason == EntitySpawnReason.SPAWN_ITEM_USE || reason == EntitySpawnReason.DISPENSER) {
            // Hatched from an egg: no ammo, no grudge, no spirit. You gather the materials to awaken her.
            this.entityData.set(DATA_AMMO, 0);
            this.entityData.set(DATA_HEAVY_AMMO, 0);
            this.entityData.set(DATA_FUEL, 0);
            this.entityData.set(DATA_MORALE, 0);
        }
        // A new carrier comes with her full air wing; only planes lost later take time to replace.
        this.entityData.set(DATA_AIR_F, maxFighters());
        this.entityData.set(DATA_AIR_B, maxBombers());
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    /** Pathfinding never takes drops that would hurt her, even mid-fight (vanilla mobs with a target accept big falls). */
    @Override
    public int getMaxFallDistance() {
        return 3;
    }

    @Override
    public boolean removeWhenFarAway(double distanceSqr) {
        return isWild() && getSize() < 2; // bosses stay
    }

    @Override
    public boolean requiresCustomPersistence() {
        return !isWild() || super.requiresCustomPersistence();
    }

    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return isWild() && super.shouldDropLoot(level);
    }

    /** Spawn rule for wild abyssals: on (or in the top block of) open water, not on peaceful. */
    public static boolean checkSeaSpawn(EntityType<? extends ShipEntity> type, ServerLevelAccessor level,
                                        EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL
                || !com.deathbelow.shincolle.ShinColleConfig.get(com.deathbelow.shincolle.ShinColleConfig.SPAWN_ABYSSALS)) {
            return false;
        }
        boolean onSurface = level.getBlockState(pos).isAir() && level.getFluidState(pos.below()).is(FluidTags.WATER);
        boolean inTopWater = level.getFluidState(pos).is(FluidTags.WATER) && level.getBlockState(pos.above()).isAir();
        if (!(onSurface || inTopWater)) {
            return false;
        }
        // Other monsters can't spawn on open water, so without limits abyssals would take
        // nearly the whole monster cap over the ocean.
        if (random.nextInt(100) >= com.deathbelow.shincolle.ShinColleConfig.get(com.deathbelow.shincolle.ShinColleConfig.SPAWN_CHANCE)) {
            return false;
        }
        return level.getEntitiesOfClass(ShipEntity.class, new AABB(pos).inflate(64.0), ShipEntity::isWild).size()
                < com.deathbelow.shincolle.ShinColleConfig.get(com.deathbelow.shincolle.ShinColleConfig.SPAWN_MAX_NEARBY);
    }

    /**
     * Firepower including level growth. Computed from the level rather than read from the
     * attribute, because attack damage isn't synced to the client.
     */
    public double getFirepower() {
        double base = this.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
        return (base + base * GROWTH_PER_LEVEL * (getShipLevel() - 1) + equipStats.firepower()) * damageMultiplier();
    }

    public SimpleContainer getCargo() {
        return cargo;
    }

    /**
     * On death, spill her cargo and equipment. Done here rather than in the loot/equipment drop step,
     * which is skipped in some cases (it didn't fire when a player killed her).
     */
    @Override
    public void die(DamageSource source) {
        if (!this.isRemoved() && !this.dead && this.level() instanceof ServerLevel level) {
            if (this.isTame() && !this.isWild()) {
                // Owned ship: she sinks into a Shipwreck that keeps everything (cargo and equipment included)
                // and can be redeployed. Death costs her one level, like the original.
                dropShipwreck(level);
                recordForOwner("sunk");
                cargo.clearContent();
                equipment.clearContent();
            } else {
                Containers.dropContents(level, this, cargo);
                Containers.dropContents(level, this, equipment);
                Containers.dropContents(level, this, work);
                cargo.clearContent();
                equipment.clearContent();
                dropBossLoot(level);
            }
        }
        super.die(source);
    }

    private void dropShipwreck(ServerLevel level) {
        int newLevel = Math.max(1, getShipLevel() - 1);
        this.entityData.set(DATA_LEVEL, newLevel);
        this.entityData.set(DATA_XP, 0);
        net.minecraft.world.level.storage.TagValueOutput out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess());
        this.saveWithoutId(out);
        net.minecraft.nbt.CompoundTag entityTag = out.buildResult(); // keeps her UUID: she's the same ship (fleets still know her)
        ItemStack wreck = com.deathbelow.shincolle.item.ShipwreckItem.create(this, entityTag, newLevel);
        net.minecraft.world.entity.item.ItemEntity drop = new net.minecraft.world.entity.item.ItemEntity(
                level, this.getX(), this.getY() + 0.5, this.getZ(), wreck);
        drop.setUnlimitedLifetime();     // never despawns
        drop.setPermanentlyInvulnerable(true); // fire, lava, explosions, cactus can't destroy it
        level.addFreshEntity(drop);
        if (this.getOwner() instanceof ServerPlayer owner) {
            owner.sendSystemMessage(Component.translatable("message.shincolle.sunk", this.getDisplayName(),
                    com.deathbelow.shincolle.item.ShipwreckItem.levelCost(newLevel)).withStyle(net.minecraft.ChatFormatting.RED));
        }
    }

    /**
     * Voice lines go through one "radio": while one ship is talking (about 3 seconds), others nearby stay quiet,
     * so loading a world or a fleet's reactions don't come out as a chorus.
     */
    private static final java.util.Map<net.minecraft.resources.ResourceKey<Level>, Long> RADIO = new java.util.HashMap<>();

    private boolean takeRadio() {
        long now = this.level().getGameTime();
        Long busy = RADIO.get(this.level().dimension());
        if (busy != null && now < busy && busy - now < 200) {
            return false;
        }
        RADIO.put(this.level().dimension(), now + 60);
        return true;
    }

    public void voice(SoundEvent sound, float volume, float pitch) {
        if (this.level().isClientSide() || takeRadio()) {
            this.playSound(sound, volume, pitch);
        }
    }

    @Override
    public void playAmbientSound() {
        // Nobody chatters in the first seconds after loading, and only one at a time after that.
        if (this.tickCount > 100 && takeRadio()) {
            super.playAmbientSound();
        }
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
