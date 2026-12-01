package com.deathbelow.shincolle.equip;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** An equipment item; goes into a ship's equipment slots. Its stats show in the tooltip (client). */
public class EquipmentItem extends Item {
    private final Equipment equipment;

    public EquipmentItem(Equipment equipment, Properties properties) {
        super(properties);
        this.equipment = equipment;
    }

    public Equipment equipment() {
        return equipment;
    }

    /** Stats of a stack, or null if it isn't equipment. */
    public static Equipment.Stats statsOf(ItemStack stack) {
        return stack.getItem() instanceof EquipmentItem e ? e.equipment.stats() : null;
    }
}
