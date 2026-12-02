package com.deathbelow.shincolle.block;

import com.deathbelow.shincolle.menu.ShipyardMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Slots: 0-3 materials (Grudge, Abyssium, ammo, Polymetal), 4 fuel, 5 output.
 * The player picks what to build (ships or equipment, once or on repeat). When all four materials
 * have at least 16 and the output is empty, the materials are taken and a build starts;
 * each tick of furnace fuel advances it by one tick.
 * Once: all of each material (up to 64) is used, then the mode switches off.
 * Repeat: after the first build, every build uses the same amounts again, until switched off.
 */
public class SmallShipyardBlockEntity extends BaseContainerBlockEntity {
    public static final int SLOT_FUEL = 4;
    public static final int SLOT_OUTPUT = 5;
    public static final int SLOTS = 6;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final int[] buildMats = new int[4];
    private int fuelLeft;
    private int fuelMax;
    private int progress;
    private int goal; // 0 = idle
    public static final int MODE_NONE = 0, MODE_SHIP = 1, MODE_EQUIP = 2;
    private int mode;          // what to build next
    private boolean repeat;
    private int buildKind = MODE_SHIP; // what the build in progress makes
    private boolean hasRecipe;  // buildMats holds the last build's amounts

    /** Synced to the screen: fuel left, fuel max, progress, goal. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> fuelLeft;
                case 1 -> fuelMax;
                case 2 -> progress;
                case 3 -> goal;
                case 4 -> mode;
                case 5 -> repeat ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int i, int value) {
            switch (i) {
                case 0 -> fuelLeft = value;
                case 1 -> fuelMax = value;
                case 2 -> progress = value;
                case 3 -> goal = value;
                case 4 -> mode = value;
                case 5 -> repeat = value != 0;
                default -> { }
            }
        }

        @Override
        public int getCount() {
            return 6;
        }
    };

    /** Instant Construction Material: the build in progress completes on the next tick. */
    public boolean finishInstantly() {
        if (goal <= 0) {
            return false;
        }
        progress = Math.max(progress, goal - 1);
        fuelLeft = Math.max(fuelLeft, 1);
        setChanged();
        return true;
    }

    /** Mode button pressed: off -> once -> repeat -> off (pressing the other mode switches to it, once). */
    public void pressMode(int pressed) {
        if (mode != pressed) {
            mode = pressed;
            repeat = false;
        } else if (!repeat) {
            repeat = true;
        } else {
            mode = MODE_NONE;
            repeat = false;
        }
        setChanged();
    }

    public SmallShipyardBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.SMALL_SHIPYARD_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SmallShipyardBlockEntity be) {
        boolean changed = false;

        if (be.goal == 0 && be.mode != MODE_NONE && be.items.get(SLOT_OUTPUT).isEmpty()) {
            int[] mats = new int[4];
            for (int i = 0; i < 4; i++) {
                ItemStack s = be.items.get(i);
                mats[i] = s.getItem() == ShipyardRecipes.materialFor(i) ? Math.min(s.getCount(), ShipyardRecipes.MAX_AMOUNT) : 0;
            }
            if (be.repeat && be.hasRecipe) {
                // Repeat: the same amounts as last time, or wait until there is enough.
                boolean enough = true;
                for (int i = 0; i < 4; i++) {
                    enough &= mats[i] >= be.buildMats[i];
                }
                mats = enough ? be.buildMats.clone() : null;
            }
            if (mats != null && ShipyardRecipes.canBuild(mats)) {
                for (int i = 0; i < 4; i++) {
                    be.items.get(i).shrink(mats[i]);
                    be.buildMats[i] = mats[i];
                }
                be.hasRecipe = true;
                be.buildKind = be.mode;
                be.goal = ShipyardRecipes.buildTicks(mats);
                be.progress = 0;
                changed = true;
            }
        }

        if (be.goal > 0) {
            if (be.fuelLeft <= 0) {
                ItemStack fuel = be.items.get(SLOT_FUEL);
                int burn = fuel.isEmpty() ? 0 : ShipyardFuel.burnTicks(fuel);
                if (burn > 0) {
                    be.fuelLeft = be.fuelMax = burn;
                    if (fuel.getItem() == Items.LAVA_BUCKET) {
                        be.items.set(SLOT_FUEL, new ItemStack(Items.BUCKET));
                    } else {
                        fuel.shrink(1);
                    }
                    changed = true;
                }
            }
            if (be.fuelLeft > 0) {
                be.fuelLeft--;
                be.progress++;
                if (be.progress >= be.goal) {
                    be.items.set(SLOT_OUTPUT, be.buildKind == MODE_EQUIP
                            ? ShipyardRecipes.rollEquipment(be.buildMats, level.getRandom())
                            : ShipyardRecipes.rollShip(be.buildMats, level.getRandom()));
                    if (!be.repeat) {
                        be.mode = MODE_NONE; // "once" is done
                    }
                    be.goal = 0;
                    be.progress = 0;
                    changed = true;
                }
            }
        }

        boolean active = be.goal > 0 && be.fuelLeft > 0;
        if (state.getValue(SmallShipyardBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(SmallShipyardBlock.ACTIVE, active), 3);
        }
        if (changed) {
            be.setChanged();
        }
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.shincolle.small_shipyard");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory playerInv) {
        return new ShipyardMenu(id, playerInv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("FuelLeft", fuelLeft);
        out.putInt("FuelMax", fuelMax);
        out.putInt("Progress", progress);
        out.putInt("Goal", goal);
        out.putInt("Mode", mode);
        out.putBoolean("Repeat", repeat);
        out.putInt("BuildKind", buildKind);
        out.putBoolean("HasRecipe", hasRecipe);
        for (int i = 0; i < 4; i++) {
            out.putInt("Mat" + i, buildMats[i]);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
        fuelLeft = in.getIntOr("FuelLeft", 0);
        fuelMax = in.getIntOr("FuelMax", 0);
        progress = in.getIntOr("Progress", 0);
        goal = in.getIntOr("Goal", 0);
        mode = in.getIntOr("Mode", MODE_NONE);
        repeat = in.getBooleanOr("Repeat", false);
        buildKind = in.getIntOr("BuildKind", MODE_SHIP);
        hasRecipe = in.getBooleanOr("HasRecipe", false);
        for (int i = 0; i < 4; i++) {
            buildMats[i] = in.getIntOr("Mat" + i, 0);
        }
    }
}
