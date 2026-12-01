package com.deathbelow.shincolle.menu;

import com.deathbelow.shincolle.block.ShipyardFuel;
import com.deathbelow.shincolle.block.ShipyardRecipes;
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

/** Small Shipyard menu; slot positions match the original GuiSmallShipyard texture. */
public class ShipyardMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;
    private final Player player;

    /** Client side. */
    public ShipyardMenu(int id, Inventory playerInv) {
        this(id, playerInv, new SimpleContainer(SmallShipyardBlockEntity.SLOTS), new SimpleContainerData(6));
    }

    public ShipyardMenu(int id, Inventory playerInv, Container container, ContainerData data) {
        super(ModMenus.SHIPYARD.get(), id);
        this.container = container;
        this.data = data;
        this.player = playerInv.player;
        container.startOpen(playerInv.player);

        for (int i = 0; i < 4; i++) {
            final int slot = i;
            addSlot(new Slot(container, i, 33 + i * 20, 29) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() == ShipyardRecipes.materialFor(slot);
                }
            });
        }
        addSlot(new Slot(container, SmallShipyardBlockEntity.SLOT_FUEL, 8, 53) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isFuel(stack);
            }
        });
        addSlot(new Slot(container, SmallShipyardBlockEntity.SLOT_OUTPUT, 134, 44) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 87 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 8 + col * 18, 145));
        }
        addDataSlots(data);
    }

    private boolean isFuel(ItemStack stack) {
        return ShipyardFuel.burnTicks(stack) > 0;
    }

    public int fuelLeft() { return data.get(0); }
    public int fuelMax() { return data.get(1); }
    public int progress() { return data.get(2); }
    public int goal() { return data.get(3); }
    public int mode() { return data.get(4); }
    public boolean repeat() { return data.get(5) != 0; }

    /** Buttons: 0 = Ships, 1 = Equipment. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if ((id == 0 || id == 1) && container instanceof SmallShipyardBlockEntity be) {
            be.pressMode(id == 0 ? SmallShipyardBlockEntity.MODE_SHIP : SmallShipyardBlockEntity.MODE_EQUIP);
            return true;
        }
        return false;
    }

    /** True when the material slots don't yet hold 16 of each. */
    public boolean missingMaterials() {
        for (int i = 0; i < 4; i++) {
            ItemStack s = this.slots.get(i).getItem();
            if (s.getItem() != ShipyardRecipes.materialFor(i) || s.getCount() < ShipyardRecipes.MIN_AMOUNT) {
                return true;
            }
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
        int machine = SmallShipyardBlockEntity.SLOTS;
        int total = this.slots.size();
        if (index < machine) {
            if (!moveItemStackTo(stack, machine, total, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            boolean moved = false;
            for (int i = 0; i < 4 && !moved; i++) {
                if (stack.getItem() == ShipyardRecipes.materialFor(i)) {
                    moved = moveItemStackTo(stack, i, i + 1, false);
                }
            }
            if (!moved && isFuel(stack)) {
                moved = moveItemStackTo(stack, SmallShipyardBlockEntity.SLOT_FUEL, SmallShipyardBlockEntity.SLOT_FUEL + 1, false);
            }
            if (!moved) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }
}
