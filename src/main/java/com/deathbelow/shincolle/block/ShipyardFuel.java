package com.deathbelow.shincolle.block;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Shipyard fuel, in ticks of building per item. (26.3's furnace fuel needs extra context to resolve.) */
public final class ShipyardFuel {
    public static int burnTicks(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.getItem() == Items.LAVA_BUCKET) return 20000;
        if (stack.getItem() == Items.COAL_BLOCK) return 16000;
        if (stack.getItem() == Items.BLAZE_ROD) return 2400;
        if (stack.getItem() == Items.COAL || stack.getItem() == Items.CHARCOAL) return 1600;
        if (stack.is(ItemTags.LOGS) || stack.is(ItemTags.PLANKS)) return 300;
        return 0;
    }

    private ShipyardFuel() {}
}
