package com.deathbelow.shincolle.block;

import com.deathbelow.shincolle.ModItems;
import com.deathbelow.shincolle.menu.LargeShipyardMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Large Shipyard core (sits in the Heavy Grudge Block).
 * Materials dropped into the deposit slots go into a stock (storage blocks count as 9);
 * each build takes the chosen amounts (100..1000 of each) from the stock.
 * Slots: 0 output, 1 fuel, 2..5 deposit (one per material: Grudge, Abyssium, ammo, Polymetal).
 */
public class LargeShipyardBlockEntity extends BaseContainerBlockEntity {
    public static final int SLOT_OUTPUT = 0, SLOT_FUEL = 1, FIRST_DEPOSIT = 2, SLOTS = 6;
    /** Kept below 32768: menu data is sent as shorts. */
    public static final int STOCK_CAP = 30000;
    public static final int DATA_COUNT = 15;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final int[] stock = new int[4];
    private final int[] amounts = {ShipyardRecipes.LARGE_MIN, ShipyardRecipes.LARGE_MIN, ShipyardRecipes.LARGE_MIN, ShipyardRecipes.LARGE_MIN};
    private final int[] buildMats = new int[4];
    private int fuelLeft, fuelMax, progress, goal;
    private int mode;               // SmallShipyardBlockEntity.MODE_*
    private boolean repeat;
    private int buildKind = SmallShipyardBlockEntity.MODE_SHIP;
    private boolean structureOk;

    /** 0 fuelLeft, 1 fuelMax, 2 progress, 3 goal, 4 mode, 5 repeat, 6-9 stock, 10-13 amounts, 14 structure ok. */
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
                case 6, 7, 8, 9 -> stock[i - 6];
                case 10, 11, 12, 13 -> amounts[i - 10];
                case 14 -> structureOk ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int i, int v) {
            switch (i) {
                case 0 -> fuelLeft = v;
                case 1 -> fuelMax = v;
                case 2 -> progress = v;
                case 3 -> goal = v;
                case 4 -> mode = v;
                case 5 -> repeat = v != 0;
                case 6, 7, 8, 9 -> stock[i - 6] = v;
                case 10, 11, 12, 13 -> amounts[i - 10] = v;
                case 14 -> structureOk = v != 0;
                default -> { }
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public LargeShipyardBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.LARGE_SHIPYARD_BE.get(), pos, state);
    }

    /** Material slot (0-3) and how many it counts for, or null if the item isn't a material. */
    public static int[] materialValue(ItemStack stack) {
        Item item = stack.getItem();
        for (int m = 0; m < 4; m++) {
            if (item == ShipyardRecipes.materialFor(m)) {
                return new int[] {m, 1};
            }
        }
        if (item == ModItems.GRUDGE_BLOCK.get()) return new int[] {ShipyardRecipes.GRUDGE, 9};
        if (item == ModItems.ABYSSIUM_BLOCK.get()) return new int[] {ShipyardRecipes.ABYSSIUM, 9};
        if (item == ModItems.POLYMETAL_BLOCK.get()) return new int[] {ShipyardRecipes.POLYMETAL, 9};
        return null;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LargeShipyardBlockEntity be) {
        boolean changed = false;
        if (level.getGameTime() % 20 == 0) {
            be.structureOk = LargeShipyardBlock.isStructureValid(level, pos);
        }

        // Deposit slots -> stock.
        for (int i = FIRST_DEPOSIT; i < SLOTS; i++) {
            ItemStack s = be.items.get(i);
            int[] mv = s.isEmpty() ? null : materialValue(s);
            if (mv != null) {
                int room = (STOCK_CAP - be.stock[mv[0]]) / mv[1];
                int take = Math.min(room, s.getCount());
                if (take > 0) {
                    be.stock[mv[0]] += take * mv[1];
                    s.shrink(take);
                    changed = true;
                }
            }
        }

        if (be.goal == 0 && be.structureOk && be.mode != SmallShipyardBlockEntity.MODE_NONE && be.items.get(SLOT_OUTPUT).isEmpty()) {
            boolean enough = ShipyardRecipes.canBuildLarge(be.amounts);
            for (int i = 0; i < 4 && enough; i++) {
                enough = be.stock[i] >= be.amounts[i];
            }
            if (enough) {
                for (int i = 0; i < 4; i++) {
                    be.stock[i] -= be.amounts[i];
                    be.buildMats[i] = be.amounts[i];
                }
                be.buildKind = be.mode;
                be.goal = ShipyardRecipes.buildTicksLarge(be.buildMats);
                be.progress = 0;
                changed = true;
            }
        }

        if (be.goal > 0 && be.structureOk) {
            if (be.fuelLeft <= 0) {
                ItemStack fuel = be.items.get(SLOT_FUEL);
                int burn = fuel.isEmpty() ? 0 : ShipyardFuel.burnTicks(fuel);
                if (burn > 0) {
                    be.fuelLeft = be.fuelMax = Math.min(burn, Short.MAX_VALUE);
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
                    boolean equip = be.buildKind == SmallShipyardBlockEntity.MODE_EQUIP;
                    be.items.set(SLOT_OUTPUT, equip
                            ? ShipyardRecipes.rollEquipment(be.buildMats, level.getRandom(), true)
                            : ShipyardRecipes.rollShip(be.buildMats, level.getRandom(), true));
                    be.goal = 0;
                    be.progress = 0;
                    if (!be.repeat) {
                        be.mode = SmallShipyardBlockEntity.MODE_NONE;
                    }
                    changed = true;
                }
            }
        }

        boolean active = be.goal > 0 && be.fuelLeft > 0 && be.structureOk;
        if (state.getValue(LargeShipyardBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(LargeShipyardBlock.ACTIVE, active), 3);
        }
        if (changed) {
            be.setChanged();
        }
    }

    /** Same buttons as the Vent: off -> once -> repeat -> off. */
    public void pressMode(int pressed) {
        if (mode != pressed) {
            mode = pressed;
            repeat = false;
        } else if (!repeat) {
            repeat = true;
        } else {
            mode = SmallShipyardBlockEntity.MODE_NONE;
            repeat = false;
        }
        setChanged();
    }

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

    public int getAmount(int material) {
        return amounts[material];
    }

    public void setAmount(int material, int value) {
        amounts[material] = Mth.clamp(value, ShipyardRecipes.LARGE_MIN, ShipyardRecipes.LARGE_MAX);
        setChanged();
    }

    /** Take up to a stack of one material back out of the stock, into the player's inventory. */
    public void withdraw(int material, Player player) {
        int n = Math.min(64, stock[material]);
        if (n <= 0) {
            return;
        }
        stock[material] -= n;
        ItemStack out = new ItemStack(ShipyardRecipes.materialFor(material), n);
        if (!player.getInventory().add(out) && !out.isEmpty()) {
            Containers.dropItemStack(player.level(), player.getX(), player.getY(), player.getZ(), out);
        }
        setChanged();
    }

    /** Broken: the stock comes out as storage blocks plus loose items. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) {
            return;
        }
        Item[] blocks = {ModItems.GRUDGE_BLOCK.get(), ModItems.ABYSSIUM_BLOCK.get(), null, ModItems.POLYMETAL_BLOCK.get()};
        for (int m = 0; m < 4; m++) {
            int left = stock[m];
            if (blocks[m] != null) {
                drop(pos, blocks[m], left / 9);
                left %= 9;
            }
            drop(pos, ShipyardRecipes.materialFor(m), left);
            stock[m] = 0;
        }
    }

    private void drop(BlockPos pos, Item item, int count) {
        while (count > 0) {
            int n = Math.min(64, count);
            Containers.dropItemStack(this.level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(item, n));
            count -= n;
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
        return Component.translatable("gui.shincolle.large_shipyard");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory playerInv) {
        return new LargeShipyardMenu(id, playerInv, this, data);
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
        for (int i = 0; i < 4; i++) {
            out.putInt("Stock" + i, stock[i]);
            out.putInt("Amount" + i, amounts[i]);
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
        mode = in.getIntOr("Mode", SmallShipyardBlockEntity.MODE_NONE);
        repeat = in.getBooleanOr("Repeat", false);
        buildKind = in.getIntOr("BuildKind", SmallShipyardBlockEntity.MODE_SHIP);
        for (int i = 0; i < 4; i++) {
            stock[i] = in.getIntOr("Stock" + i, 0);
            amounts[i] = in.getIntOr("Amount" + i, ShipyardRecipes.LARGE_MIN);
            buildMats[i] = in.getIntOr("Mat" + i, 0);
        }
    }
}
