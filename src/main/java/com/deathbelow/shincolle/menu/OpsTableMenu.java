package com.deathbelow.shincolle.menu;

import com.deathbelow.shincolle.block.CraneBlockEntity;
import com.deathbelow.shincolle.block.OpsTableBlockEntity;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Operations Table: two job slots (what to cook and the fuel, the Recipe Paper, seeds, breeding food) plus your
 * inventory. Buttons: 0-8 set the job, 100+i cycle crane i's mode, 200+i toggle standby for ship row i.
 */
public class OpsTableMenu extends AbstractContainerMenu {
    public static final int JOB_X = 212, JOB_Y = 27, INV_Y = 158;
    private final OpsTableBlockEntity table;
    private final BlockPos pos;

    public static OpsTableMenu fromNetwork(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        OpsTableBlockEntity t = inv.player.level().getBlockEntity(pos) instanceof OpsTableBlockEntity b ? b : null;
        return new OpsTableMenu(id, inv, t, pos);
    }

    public OpsTableMenu(int id, Inventory inv, OpsTableBlockEntity table) {
        this(id, inv, table, table.getBlockPos());
    }

    private OpsTableMenu(int id, Inventory inv, OpsTableBlockEntity table, BlockPos pos) {
        super(ModMenus.OPS_TABLE.get(), id);
        this.table = table;
        this.pos = pos;
        Container items = table != null ? table.getItems() : new SimpleContainer(2);
        for (int i = 0; i < 2; i++) {
            addSlot(new Slot(items, i, JOB_X + i * 20, JOB_Y));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col + row * 9 + 9, 48 + col * 18, INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inv, col, 48 + col * 18, INV_Y + 58));
        }
    }

    public OpsTableBlockEntity getTable() {
        return table;
    }

    public BlockPos getPos() {
        return pos;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (table == null) {
            return false;
        }
        if (id >= 0 && id < 100) {
            table.setJob(id);
            return true;
        }
        if (id >= 100 && id < 200) {
            int i = id - 100;
            if (i < table.cranes().size() && player.level().getBlockEntity(table.cranes().get(i)) instanceof CraneBlockEntity c) {
                c.setMode(c.mode() + 1);
                return true;
            }
            return false;
        }
        if (id >= 200 && id < 300) {
            int i = id - 200;
            if (i < table.shipRows().size()) {
                table.toggleStandby(UUID.fromString(table.shipRows().get(i).split("\\|")[0]));
                return true;
            }
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved = index < 2 ? moveItemStackTo(stack, 2, slots.size(), true) : moveItemStackTo(stack, 0, 2, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return table != null && !table.isRemoved() && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 64.0;
    }
}
