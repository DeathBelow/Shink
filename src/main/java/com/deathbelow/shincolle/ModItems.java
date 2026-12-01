package com.deathbelow.shincolle;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ShinColle.MOD_ID);

    // First test item, so the first build is visible in-game.
    public static final DeferredItem<Item> ABYSS_METAL = ITEMS.registerSimpleItem("abyss_metal");

    private ModItems() {}
}
