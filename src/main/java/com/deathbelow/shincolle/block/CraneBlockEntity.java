package com.deathbelow.shincolle.block;

import com.deathbelow.shincolle.ModItems;
import com.deathbelow.shincolle.entity.ShipEntity;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * Crane: moves items between a chest and a ship of its owner standing below or next to it (within 2 blocks
 * around, 4 below). Modes: unload (ship cargo into the chest), load (chest into her cargo), resupply (only ammo,
 * heavy ammo and grudge from the chest). The chest is the one linked with the Target Wrench, or one touching the crane.
 */
public class CraneBlockEntity extends BlockEntity {
    public static final int UNLOAD = 0, LOAD = 1, SUPPLY = 2;
    private int mode = UNLOAD;
    private UUID owner;
    private BlockPos chest;

    public CraneBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.CRANE_BE.get(), pos, state);
    }

    public int mode() {
        return mode;
    }

    public int cycleMode() {
        mode = (mode + 1) % 3;
        setChanged();
        return mode;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    /** Placed before owners were recorded: the first player to use it owns it. */
    public void claim(UUID player) {
        if (owner == null) {
            setOwner(player);
        }
    }

    public void setChest(BlockPos chest) {
        this.chest = chest;
        setChanged();
    }

    private Container findChest(Level level) {
        if (chest != null && level.getBlockEntity(chest) instanceof Container c) {
            return c;
        }
        for (Direction d : Direction.values()) {
            if (level.getBlockEntity(worldPosition.relative(d)) instanceof Container c && !(c instanceof CraneBlockEntity)) {
                return c;
            }
        }
        return null;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CraneBlockEntity be) {
        if (level.getGameTime() % 10 != 0 || be.owner == null) {
            return;
        }
        Container chest = be.findChest(level);
        if (chest == null) {
            return;
        }
        AABB area = new AABB(pos).inflate(2, 0, 2).expandTowards(0, -4, 0);
        List<ShipEntity> ships = level.getEntitiesOfClass(ShipEntity.class, area,
                s -> s.isAlive() && s.getOwnerReference() != null && be.owner.equals(s.getOwnerReference().getUUID()));
        if (ships.isEmpty()) {
            return;
        }
        ShipEntity ship = ships.get(0);
        boolean moved = switch (be.mode) {
            case LOAD -> move(chest, ship.getCargo(), null);
            case SUPPLY -> move(chest, ship.getCargo(), List.of(ModItems.AMMO.get(), ModItems.HEAVY_AMMO.get(), ModItems.GRUDGE.get()));
            default -> move(ship.getCargo(), chest, null);
        };
        if (moved && level instanceof ServerLevel server) {
            for (double y = 0; y < pos.getY() - ship.getY(); y += 0.5) {
                server.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() - y, pos.getZ() + 0.5, 1, 0, 0, 0, 0);
            }
            chest.setChanged();
        }
    }

    /** Moves up to one stack (max 16 items) from one container to the other. */
    private static boolean move(Container from, Container to, List<Item> only) {
        for (int i = 0; i < from.getContainerSize(); i++) {
            ItemStack s = from.getItem(i);
            if (s.isEmpty() || (only != null && !only.contains(s.getItem()))) {
                continue;
            }
            ItemStack part = s.copyWithCount(Math.min(16, s.getCount()));
            int left = insert(to, part);
            int moved = part.getCount() - left;
            if (moved > 0) {
                s.shrink(moved);
                from.setItem(i, s);
                from.setChanged();
                to.setChanged();
                return true;
            }
        }
        return false;
    }

    /** Inserts into existing stacks first, then empty slots. Returns how many didn't fit. */
    private static int insert(Container to, ItemStack stack) {
        int left = stack.getCount();
        for (int pass = 0; pass < 2 && left > 0; pass++) {
            for (int i = 0; i < to.getContainerSize() && left > 0; i++) {
                if (!to.canPlaceItem(i, stack)) {
                    continue;
                }
                ItemStack t = to.getItem(i);
                if (pass == 0 && !t.isEmpty() && ItemStack.isSameItemSameComponents(t, stack)) {
                    int room = Math.min(t.getMaxStackSize(), to.getMaxStackSize()) - t.getCount();
                    int n = Math.min(room, left);
                    if (n > 0) {
                        t.grow(n);
                        to.setItem(i, t);
                        left -= n;
                    }
                } else if (pass == 1 && t.isEmpty()) {
                    int n = Math.min(left, Math.min(stack.getMaxStackSize(), to.getMaxStackSize()));
                    to.setItem(i, stack.copyWithCount(n));
                    left -= n;
                }
            }
        }
        return left;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Mode", mode);
        if (owner != null) {
            out.putString("Owner", owner.toString());
        }
        if (chest != null) {
            out.putInt("ChestX", chest.getX());
            out.putInt("ChestY", chest.getY());
            out.putInt("ChestZ", chest.getZ());
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        mode = in.getIntOr("Mode", UNLOAD);
        String o = in.getStringOr("Owner", "");
        owner = o.isEmpty() ? null : UUID.fromString(o);
        chest = in.getInt("ChestY").isPresent()
                ? new BlockPos(in.getIntOr("ChestX", 0), in.getIntOr("ChestY", 0), in.getIntOr("ChestZ", 0)) : null;
    }
}
