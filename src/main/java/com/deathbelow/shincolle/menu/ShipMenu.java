package com.deathbelow.shincolle.menu;

import com.deathbelow.shincolle.entity.ShipEntity;
import com.deathbelow.shincolle.equip.EquipmentItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Ship screen: the ship's cargo (3 x 6), her 6 equipment slots, plus the player's inventory.
 * Slot positions match the original GuiShipInventory texture.
 * Buttons go through vanilla's menu-button packet, handled in {@link #clickMenuButton}.
 */
public class ShipMenu extends AbstractContainerMenu {
    public static final int BUTTON_SIT = 0;
    public static final int BUTTON_COMBAT = 1;
    public static final int BUTTON_RESUPPLY = 2;
    public static final int BUTTON_ONSIGHT = 3;
    public static final int BUTTON_PICKUP = 4;
    public static final int BUTTON_LIGHT = 5;
    public static final int BUTTON_HEAVY = 6;
    public static final int BUTTON_TURRET = 7;
    public static final int BUTTON_LEAVE_FLEET = 8;
    public static final int BUTTON_TASK = 9;
    /** Work slots show only on the Work tab (the client screen flips this; the server keeps them on). */
    public boolean workSlotsActive = true;
    public static final int WORK_X = 179, WORK_Y = 151;
    /** Slider values are sent as SETTING * 1000 + value. */
    public static final int SETTING_FOLLOW_MIN = 1, SETTING_FOLLOW_MAX = 2, SETTING_FLEE = 3;

    private final ShipEntity ship;
    private final int cargoSize;

    public ShipMenu(int id, Inventory playerInv, ShipEntity ship) {
        super(ModMenus.SHIP.get(), id);
        this.ship = ship;
        SimpleContainer cargo = ship.getCargo();
        this.cargoSize = cargo.getContainerSize();
        cargo.startOpen(playerInv.player);
        SimpleContainer equip = ship.getEquipment();
        equip.startOpen(playerInv.player);
        ship.addViewer(playerInv.player);

        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new Slot(cargo, col + row * 3, 8 + col * 18, 18 + row * 18));
            }
        }
        for (int i = 0; i < ShipEntity.EQUIP_SLOTS; i++) {
            addSlot(new Slot(equip, i, 144, 18 + i * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof EquipmentItem e
                            && (!e.equipment().kind().carrierOnly() || ship.stats().carrier());
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        SimpleContainer work = ship.getWork();
        work.startOpen(playerInv.player);
        for (int i = 0; i < 2; i++) {
            addSlot(new Slot(work, i, WORK_X + i * 22, WORK_Y) {
                @Override
                public boolean isActive() {
                    return workSlotsActive;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 132 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 8 + col * 18, 190));
        }
    }

    /** Client side: the server sends the ship's entity id. */
    public static ShipMenu fromNetwork(int id, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        Entity e = playerInv.player.level().getEntity(buf.readVarInt());
        if (!(e instanceof ShipEntity ship)) {
            throw new IllegalStateException("Ship menu opened for a missing entity");
        }
        return new ShipMenu(id, playerInv, ship);
    }

    public ShipEntity getShip() {
        return ship;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!ship.isOwnedBy(player)) {
            return false;
        }
        if (id >= 1000) {
            int value = id % 1000;
            switch (id / 1000) {
                case SETTING_FOLLOW_MIN -> ship.setFollowMin(value);
                case SETTING_FOLLOW_MAX -> ship.setFollowMax(value);
                case SETTING_FLEE -> ship.setFleeHp(value);
                default -> { return false; }
            }
            return true;
        }
        switch (id) {
            case BUTTON_SIT -> ship.toggleSitting();
            case BUTTON_COMBAT -> ship.setPassive(!ship.isPassive());
            case BUTTON_RESUPPLY -> ship.resupplyFrom(player);
            case BUTTON_ONSIGHT -> ship.setOnsight(!ship.isOnsight());
            case BUTTON_PICKUP -> ship.setPickupEnabled(!ship.isPickupEnabled());
            case BUTTON_LIGHT -> ship.setUseLightGuns(!ship.usesLightGuns());
            case BUTTON_HEAVY -> ship.setUseHeavyGuns(!ship.usesHeavyGuns());
            case BUTTON_TURRET -> ship.setTurretMode(!ship.isTurretMode());
            case BUTTON_LEAVE_FLEET -> ship.leaveFleet();
            case BUTTON_TASK -> ship.cycleTask();
            default -> { return false; }
        }
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return ship.isAlive() && ship.isOwnedBy(player) && player.distanceToSqr(ship) < 64.0;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        ship.getCargo().stopOpen(player);
        ship.getEquipment().stopOpen(player);
        ship.getWork().stopOpen(player);
        ship.removeViewer(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int total = this.slots.size();
        int shipSlots = cargoSize + ShipEntity.EQUIP_SLOTS + 2; // cargo, equipment, work
        if (index < shipSlots) {
            if (!moveItemStackTo(stack, shipSlots, total, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Equipment goes onto the ship first, everything else (and spare equipment) into the cargo.
            boolean moved = stack.getItem() instanceof EquipmentItem && moveItemStackTo(stack, cargoSize, cargoSize + ShipEntity.EQUIP_SLOTS, false);
            if (!moved && !moveItemStackTo(stack, 0, cargoSize, false)) {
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
