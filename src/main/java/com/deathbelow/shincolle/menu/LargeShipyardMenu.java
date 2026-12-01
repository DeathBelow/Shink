package com.deathbelow.shincolle.menu;

import com.deathbelow.shincolle.block.LargeShipyardBlockEntity;
import com.deathbelow.shincolle.block.ShipyardFuel;
import com.deathbelow.shincolle.block.SmallShipyardBlockEntity;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Large Shipyard menu; slot positions match the original GuiLargeShipyard texture. */
public class LargeShipyardMenu extends AbstractContainerMenu {
    public static final int BUTTON_SHIPS = 0, BUTTON_EQUIP = 1, BUTTON_WITHDRAW = 2; // +material (2..5)
    /** Amount changes are sent as AMOUNT_BASE + material * 2000 + value. */
    public static final int AMOUNT_BASE = 10000;

    private final Container container;
    private final ContainerData data;

    public LargeShipyardMenu(int id, Inventory playerInv) {
        this(id, playerInv, new SimpleContainer(LargeShipyardBlockEntity.SLOTS), new SimpleContainerData(LargeShipyardBlockEntity.DATA_COUNT));
    }

    public LargeShipyardMenu(int id, Inventory playerInv, Container container, ContainerData data) {
        super(ModMenus.LARGE_SHIPYARD.get(), id);
        this.container = container;
        this.data = data;
        container.startOpen(playerInv.player);

        addSlot(new Slot(container, LargeShipyardBlockEntity.SLOT_OUTPUT, 168, 51) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        addSlot(new Slot(container, LargeShipyardBlockEntity.SLOT_FUEL, 25, 116) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ShipyardFuel.burnTicks(stack) > 0;
            }
        });
        for (int i = LargeShipyardBlockEntity.FIRST_DEPOSIT; i < LargeShipyardBlockEntity.SLOTS; i++) {
            final int material = i - LargeShipyardBlockEntity.FIRST_DEPOSIT;
            addSlot(new Slot(container, i, 43 + material * 18, 116) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    int[] mv = LargeShipyardBlockEntity.materialValue(stack);
                    return mv != null && mv[0] == material;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 25 + col * 18, 141 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 25 + col * 18, 199));
        }
        addDataSlots(data);
    }

    public int fuelLeft() { return data.get(0); }
    public int fuelMax() { return data.get(1); }
    public int progress() { return data.get(2); }
    public int goal() { return data.get(3); }
    public int mode() { return data.get(4); }
    public boolean repeat() { return data.get(5) != 0; }
    public int stock(int m) { return data.get(6 + m); }
    public int amount(int m) { return data.get(10 + m); }
    public boolean structureOk() { return data.get(14) != 0; }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(container instanceof LargeShipyardBlockEntity be)) {
            return false;
        }
        if (id == BUTTON_SHIPS || id == BUTTON_EQUIP) {
            be.pressMode(id == BUTTON_SHIPS ? SmallShipyardBlockEntity.MODE_SHIP : SmallShipyardBlockEntity.MODE_EQUIP);
            return true;
        }
        if (id >= BUTTON_WITHDRAW && id < BUTTON_WITHDRAW + 4) {
            be.withdraw(id - BUTTON_WITHDRAW, player);
            return true;
        }
        if (id >= AMOUNT_BASE && id < AMOUNT_BASE + 8000) {
            int v = id - AMOUNT_BASE;
            be.setAmount(v / 2000, v % 2000);
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        container.stopOpen(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int machine = LargeShipyardBlockEntity.SLOTS;
        int total = this.slots.size();
        if (index < machine) {
            if (!moveItemStackTo(stack, machine, total, true)) {
                return ItemStack.EMPTY;
            }
        } else if (LargeShipyardBlockEntity.materialValue(stack) != null) {
            int slotIndex = LargeShipyardBlockEntity.FIRST_DEPOSIT + LargeShipyardBlockEntity.materialValue(stack)[0];
            if (!moveItemStackTo(stack, slotIndex, slotIndex + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (ShipyardFuel.burnTicks(stack) > 0) {
            if (!moveItemStackTo(stack, LargeShipyardBlockEntity.SLOT_FUEL, LargeShipyardBlockEntity.SLOT_FUEL + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }
}
