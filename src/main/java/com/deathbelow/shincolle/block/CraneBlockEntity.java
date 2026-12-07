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
 * Crane: moves items between a chest and the ships of its owner below or next to it (within 4 blocks
 * around, 5 below), taking turns between ships. Modes: unload (ship cargo into the chest), load (chest into her cargo), resupply (only ammo,
 * heavy ammo and grudge from the chest). The chest is the one linked with the Target Wrench, or one touching the crane.
 */
public class CraneBlockEntity extends BlockEntity {
    public static final int UNLOAD = 0, LOAD = 1, SUPPLY = 2;
    private int mode = UNLOAD;
    private UUID owner;
    private BlockPos chest;
    private int turn;
    /** When each ship was last given or relieved of something (for waypoint stops: she waits while she's being served). */
    private final java.util.Map<UUID, Long> served = new java.util.HashMap<>();
    /** Resupply: what a ship keeps in her cargo; she takes only up to this, so the rest of the fleet gets some too. */
    private static final int KEEP_AMMO = 64, KEEP_HEAVY = 32, KEEP_GRUDGE = 16;

    public CraneBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.CRANE_BE.get(), pos, state);
    }

    public int mode() {
        return mode;
    }

    /** Name from a Name Tag (shown on the Operations Table), or empty. */
    private String tag = "";

    public String getTag() {
        return tag;
    }

    public void setTag(String t) {
        tag = t.length() > 16 ? t.substring(0, 16) : t;
        setChanged();
    }

    public UUID owner() {
        return owner;
    }

    public void setMode(int m) {
        mode = Math.floorMod(m, 3);
        setChanged();
    }

    public Container chest(Level level) {
        return findChest(level);
    }

    /** The chest it works with (linked or touching), or null. */
    public BlockPos chestPos(Level level) {
        if (chest != null && level.getBlockEntity(chest) instanceof Container) {
            return chest;
        }
        for (Direction d : Direction.values()) {
            if (level.getBlockEntity(worldPosition.relative(d)) instanceof Container c && !(c instanceof CraneBlockEntity)) {
                return worldPosition.relative(d);
            }
        }
        return null;
    }

    /** The space where it serves ships: 4 blocks around, from 1 above down to 6 below. */
    public AABB serviceArea() {
        return new AABB(worldPosition).inflate(4, 1, 4).expandTowards(0, -5, 0);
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
        AABB area = be.serviceArea();
        List<ShipEntity> ships = level.getEntitiesOfClass(ShipEntity.class, area,
                s -> s.isAlive() && s.getOwnerReference() != null && be.owner.equals(s.getOwnerReference().getUUID()));
        if (ships.isEmpty()) {
            return;
        }
        // Take turns: one ship per cycle, so a whole fleet shares the chest instead of the first one taking it all.
        // In fleet order (flagship first), then the rest.
        ships.sort(java.util.Comparator.<ShipEntity>comparingInt(s -> s.getFleetSlot() < 0 ? 99 : s.getFleetSlot())
                .thenComparing(s -> s.getUUID()));
        boolean moved = false;
        ShipEntity ship = null;
        for (int k = 0; k < ships.size() && !moved; k++) {
            ship = ships.get((be.turn + k) % ships.size());
            moved = switch (be.mode) {
                case LOAD -> move(chest, ship.getCargo(), null, 0, batch(ship));
                case SUPPLY -> supply(chest, ship);
                default -> unload(ship, chest);
            };
            if (moved) {
                be.served.put(ship.getUUID(), level.getGameTime());
                be.turn = (be.turn + k + 1) % ships.size();
            }
        }
        if (moved && level instanceof ServerLevel server) {
            for (double y = 0; y < pos.getY() - ship.getY(); y += 0.5) {
                server.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() - y, pos.getZ() + 0.5, 1, 0, 0, 0, 0);
            }
            chest.setChanged();
        }
    }

    /** True while this crane is still giving her things or taking them (a ship stopping at a waypoint waits for it). */
    public boolean isServing(ShipEntity ship) {
        Long t = served.get(ship.getUUID());
        return t != null && level != null && level.getGameTime() - t < 40;
    }

    /** Resupply only what she's missing (ammo, heavy ammo, grudge up to a small stock). */
    private static boolean supply(Container chest, ShipEntity ship) {
        Item[] items = {ModItems.AMMO.get(), ModItems.HEAVY_AMMO.get(), ModItems.GRUDGE.get()};
        int m = ship.hasDrum() ? 2 : 1; // a Drum Canister carries twice the stock
        int[] keep = {KEEP_AMMO * m, KEEP_HEAVY * m, KEEP_GRUDGE * m};
        for (int k = 0; k < items.length; k++) {
            int have = ship.getCargo().countItem(items[k]);
            if (have < keep[k] && move(chest, ship.getCargo(), List.of(items[k]), keep[k] - have, batch(ship))) {
                return true;
            }
        }
        return false;
    }

    /** Items per turn: 16, or 64 with a Drum Canister. */
    private static int batch(ShipEntity ship) {
        return ship.hasDrum() ? 64 : 16;
    }

    /** Moves up to {@code batch} items (and at most {@code max}, if above 0) from one container to the other. */
    /** Unload: everything but her reserve (ammo, heavy ammo, grudge, combat rations). */
    private static boolean unload(ShipEntity ship, Container chest) {
        return move(ship.getCargo(), chest, null, 0, batch(ship), ShipEntity::isReserveItem);
    }

    private static boolean move(Container from, Container to, List<Item> only, int max, int batch) {
        return move(from, to, only, max, batch, s -> false);
    }

    private static boolean move(Container from, Container to, List<Item> only, int max, int batch,
                                java.util.function.Predicate<ItemStack> keep) {
        for (int i = 0; i < from.getContainerSize(); i++) {
            ItemStack s = from.getItem(i);
            if (s.isEmpty() || (only != null && !only.contains(s.getItem())) || keep.test(s)) {
                continue;
            }
            ItemStack part = s.copyWithCount(Math.min(max > 0 ? Math.min(batch, max) : batch, s.getCount()));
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
        out.putString("Tag", tag);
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
        tag = in.getStringOr("Tag", "");
        String o = in.getStringOr("Owner", "");
        owner = o.isEmpty() ? null : UUID.fromString(o);
        chest = in.getInt("ChestY").isPresent()
                ? new BlockPos(in.getIntOr("ChestX", 0), in.getIntOr("ChestY", 0), in.getIntOr("ChestZ", 0)) : null;
    }
}
