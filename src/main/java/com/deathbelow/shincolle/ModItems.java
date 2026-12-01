package com.deathbelow.shincolle;

import com.deathbelow.shincolle.entity.ModEntities;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ShinColle.MOD_ID);

    // First test item, so the first build is visible in-game.
    public static final DeferredItem<Item> ABYSS_METAL = ITEMS.registerSimpleItem("abyss_metal");

    public static final DeferredItem<SpawnEggItem> AKATSUKI_SPAWN_EGG = ITEMS.registerItem("akatsuki_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.AKATSUKI.get()));
    public static final DeferredItem<SpawnEggItem> KONGOU_SPAWN_EGG = ITEMS.registerItem("kongou_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.KONGOU.get()));
    public static final DeferredItem<SpawnEggItem> DESTROYER_I_SPAWN_EGG = ITEMS.registerItem("destroyer_i_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.DESTROYER_I.get()));

    private ModItems() {}
}
