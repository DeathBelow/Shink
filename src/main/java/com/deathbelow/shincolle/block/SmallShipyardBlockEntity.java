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
 * When all four materials have at least 16 and the output is empty, the materials are taken
 * and a build starts; each tick of furnace fuel advances it by one tick.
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

    /** Synced to the screen: fuel left, fuel max, progress, goal. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> fuelLeft;
                case 1 -> fuelMax;
                case 2 -> progress;
                case 3 -> goal;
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
                default -> { }
            }
        }

        @Override
        public int getCount() {
            return 4;
        }
    };

    public SmallShipyardBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.SMALL_SHIPYARD_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SmallShipyardBlockEntity be) {
        boolean changed = false;

        if (be.goal == 0 && be.items.get(SLOT_OUTPUT).isEmpty()) {
            int[] mats = new int[4];
            for (int i = 0; i < 4; i++) {
                ItemStack s = be.items.get(i);
                mats[i] = s.getItem() == ShipyardRecipes.materialFor(i) ? Math.min(s.getCount(), ShipyardRecipes.MAX_AMOUNT) : 0;
            }
            if (ShipyardRecipes.canBuild(mats)) {
                for (int i = 0; i < 4; i++) {
                    be.items.get(i).shrink(mats[i]);
                    be.buildMats[i] = mats[i];
                }
                be.goal = ShipyardRecipes.buildTicks(mats);
                be.progress = 0;
                changed = true;
            }
        }

        if (be.goal > 0) {
            if (be.fuelLeft <= 0) {
                ItemStack fuel = be.items.get(SLOT_FUEL);
                int burn = fuel.isEmpty() ? 0 : level.fuelValues().burnDuration(fuel);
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
                    be.items.set(SLOT_OUTPUT, ShipyardRecipes.rollShip(be.buildMats, level.getRandom()));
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
        for (int i = 0; i < 4; i++) {
            buildMats[i] = in.getIntOr("Mat" + i, 0);
        }
    }
}
