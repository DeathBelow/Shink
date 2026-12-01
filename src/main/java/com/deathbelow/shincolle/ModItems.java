package com.deathbelow.shincolle;

import com.deathbelow.shincolle.block.ModBlocks;
import com.deathbelow.shincolle.entity.ModEntities;
import com.deathbelow.shincolle.equip.Equipment;
import com.deathbelow.shincolle.equip.EquipmentItem;
import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ShinColle.MOD_ID);

    // First test item, so the first build is visible in-game.
    public static final DeferredItem<Item> ABYSS_METAL = ITEMS.registerSimpleItem("abyss_metal");

    // Resources dropped by wild abyssals (original ShinColle items/textures).
    public static final DeferredItem<Item> GRUDGE = ITEMS.registerSimpleItem("grudge");
    public static final DeferredItem<Item> AMMO = ITEMS.registerSimpleItem("ammo");
    public static final DeferredItem<Item> HEAVY_AMMO = ITEMS.registerSimpleItem("heavy_ammo");
    public static final DeferredItem<Item> POLYMETAL = ITEMS.registerSimpleItem("polymetal");

    public static final DeferredItem<Item> ABYSSIUM_NUGGET = ITEMS.registerSimpleItem("abyssium_nugget");
    public static final DeferredItem<Item> POLYMETAL_NUGGET = ITEMS.registerSimpleItem("polymetal_nugget");

    public static final DeferredItem<BlockItem> SMALL_SHIPYARD = ITEMS.registerSimpleBlockItem(ModBlocks.SMALL_SHIPYARD);
    public static final DeferredItem<BlockItem> POLYMETAL_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.POLYMETAL_ORE);
    public static final DeferredItem<BlockItem> POLYMETAL_GRAVEL = ITEMS.registerSimpleBlockItem(ModBlocks.POLYMETAL_GRAVEL);
    public static final DeferredItem<BlockItem> POLYMETAL_BLOCK = ITEMS.registerSimpleBlockItem(ModBlocks.POLYMETAL_BLOCK);
    public static final DeferredItem<BlockItem> ABYSSIUM_BLOCK = ITEMS.registerSimpleBlockItem(ModBlocks.ABYSSIUM_BLOCK);
    public static final DeferredItem<BlockItem> GRUDGE_BLOCK = ITEMS.registerSimpleBlockItem(ModBlocks.GRUDGE_BLOCK);
    public static final DeferredItem<BlockItem> HEAVY_GRUDGE_BLOCK = ITEMS.registerSimpleBlockItem(ModBlocks.HEAVY_GRUDGE_BLOCK);

    public static final DeferredItem<SpawnEggItem> AKATSUKI_SPAWN_EGG = ITEMS.registerItem("akatsuki_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.AKATSUKI.get()));
    public static final DeferredItem<SpawnEggItem> KONGOU_SPAWN_EGG = ITEMS.registerItem("kongou_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.KONGOU.get()));
    public static final DeferredItem<SpawnEggItem> DESTROYER_I_SPAWN_EGG = ITEMS.registerItem("destroyer_i_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.DESTROYER_I.get()));

    public static final DeferredItem<SpawnEggItem> HIBIKI_SPAWN_EGG = ITEMS.registerItem("hibiki_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.HIBIKI.get()));
    public static final DeferredItem<SpawnEggItem> IKAZUCHI_SPAWN_EGG = ITEMS.registerItem("ikazuchi_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.IKAZUCHI.get()));
    public static final DeferredItem<SpawnEggItem> INAZUMA_SPAWN_EGG = ITEMS.registerItem("inazuma_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.INAZUMA.get()));
    public static final DeferredItem<SpawnEggItem> DESTROYER_RO_SPAWN_EGG = ITEMS.registerItem("destroyer_ro_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.DESTROYER_RO.get()));
    public static final DeferredItem<SpawnEggItem> DESTROYER_HA_SPAWN_EGG = ITEMS.registerItem("destroyer_ha_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.DESTROYER_HA.get()));
    public static final DeferredItem<SpawnEggItem> DESTROYER_NI_SPAWN_EGG = ITEMS.registerItem("destroyer_ni_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.DESTROYER_NI.get()));

    /** An owned ship's remains; right-click to redeploy her. */
    public static final DeferredItem<com.deathbelow.shincolle.item.ShipwreckItem> SHIPWRECK = ITEMS.registerItem("shipwreck",
            com.deathbelow.shincolle.item.ShipwreckItem::new, p -> p.stacksTo(1).component(
                    net.minecraft.core.component.DataComponents.DAMAGE_RESISTANT,
                    new net.minecraft.world.item.component.DamageResistant(net.minecraft.tags.TagKey.create(
                            net.minecraft.core.registries.Registries.DAMAGE_TYPE,
                            net.minecraft.resources.Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "shipwreck_immune")))));

    /** Ship equipment, one item per entry in {@link Equipment#ALL}. */
    public static final List<DeferredItem<EquipmentItem>> EQUIPMENT = Equipment.ALL.stream()
            .map(eq -> ITEMS.registerItem(eq.id(), p -> new EquipmentItem(eq, p), p -> p.stacksTo(1)))
            .toList();

    private ModItems() {}
}
