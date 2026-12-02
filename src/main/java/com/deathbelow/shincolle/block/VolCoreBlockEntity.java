package com.deathbelow.shincolle.block;

import com.deathbelow.shincolle.ModItems;
import com.deathbelow.shincolle.entity.Aircraft;
import com.deathbelow.shincolle.entity.ShipEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * Vol Core (original): burns grudge. Next to water it heals and cheers up ships resting nearby (6 blocks, not
 * fighting); without water around it, it sets fire to everything nearby that isn't a ship or a plane.
 * Feed it grudge or grudge blocks by right-clicking, or with a hopper.
 */
public class VolCoreBlockEntity extends BlockEntity implements Container {
    public static final int POWER_PER_GRUDGE = 600, MAX_POWER = 64 * POWER_PER_GRUDGE, COST = 20;
    private final NonNullList<ItemStack> fuel = NonNullList.withSize(1, ItemStack.EMPTY);
    private int power;

    public VolCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.VOL_CORE_BE.get(), pos, state);
    }

    public int power() {
        return power;
    }

    public static int fuelValue(ItemStack s) {
        if (s.getItem() == ModItems.GRUDGE.get()) {
            return POWER_PER_GRUDGE;
        }
        if (s.getItem() == ModItems.GRUDGE_BLOCK.get()) {
            return POWER_PER_GRUDGE * 9;
        }
        return 0;
    }

    /** Right-click with grudge: takes as much as it can hold. */
    public int feed(ItemStack s) {
        int v = fuelValue(s);
        int n = 0;
        while (v > 0 && !s.isEmpty() && power + v <= MAX_POWER) {
            power += v;
            s.shrink(1);
            n++;
        }
        setChanged();
        return n;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, VolCoreBlockEntity be) {
        if (!be.fuel.get(0).isEmpty()) {
            be.feed(be.fuel.get(0));
        }
        boolean active = be.power >= COST;
        if (state.getValue(VolCoreBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(VolCoreBlock.ACTIVE, active), 3);
        }
        if (!active || level.getGameTime() % 32 != 0 || !(level instanceof ServerLevel server)) {
            return;
        }
        be.power -= COST;
        be.setChanged();
        AABB area = new AABB(pos).inflate(6);
        if (nearWater(level, pos)) {
            for (ShipEntity s : level.getEntitiesOfClass(ShipEntity.class, area, s -> s.isAlive() && s.getTarget() == null)) {
                if (s.getHealth() < s.getMaxHealth()) {
                    s.heal(s.getMaxHealth() * 0.01F + 4F);
                    server.sendParticles(ParticleTypes.HAPPY_VILLAGER, s.getX(), s.getY(1.0), s.getZ(), 3, 0.3, 0.3, 0.3, 0);
                }
                if (s.getMorale() < 5400) {
                    s.addMorale(80);
                    server.sendParticles(ParticleTypes.NOTE, s.getX(), s.getY(1.0) + 0.3, s.getZ(), 1, 0.2, 0.1, 0.2, 0.5);
                }
            }
            server.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 4, 0.3, 0.1, 0.3, 0.02);
        } else {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area,
                    e -> e.isAlive() && !(e instanceof ShipEntity) && !(e instanceof Aircraft)
                            && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
                e.igniteForSeconds(2);
                e.hurtServer(server, server.damageSources().inFire(), 4F);
            }
        }
    }

    /** Water anywhere in the 3x3x3 around it (sides, corners, above or below). */
    public static boolean nearWater(Level level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (level.getFluidState(p).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    // ---- one fuel slot, for hoppers ----

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return fuel.get(0).isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return fuel.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        return ContainerHelper.removeItem(fuel, slot, count);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(fuel, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        fuel.set(slot, stack);
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return fuelValue(stack) > 0;
    }

    @Override
    public boolean stillValid(Player player) {
        return false;
    }

    @Override
    public void clearContent() {
        fuel.clear();
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Power", power);
        ContainerHelper.saveAllItems(out, fuel);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        power = in.getIntOr("Power", 0);
        ContainerHelper.loadAllItems(in, fuel);
    }
}
