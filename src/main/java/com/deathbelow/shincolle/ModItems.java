package com.deathbelow.shincolle;

import com.deathbelow.shincolle.block.ModBlocks;
import com.deathbelow.shincolle.entity.ModEntities;
import com.deathbelow.shincolle.equip.Equipment;
import com.deathbelow.shincolle.equip.EquipmentItem;
import java.util.List;
import net.minecraft.world.item.ItemStack;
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
    public static final DeferredItem<BlockItem> CRANE = ITEMS.registerSimpleBlockItem(ModBlocks.CRANE);
    public static final DeferredItem<BlockItem> ADMIRAL_DESK = ITEMS.registerSimpleBlockItem(ModBlocks.ADMIRAL_DESK);
    public static final DeferredItem<BlockItem> OPS_TABLE = ITEMS.registerSimpleBlockItem(ModBlocks.OPS_TABLE);
    public static final DeferredItem<BlockItem> WAYPOINT = ITEMS.registerSimpleBlockItem(ModBlocks.WAYPOINT);
    public static final DeferredItem<BlockItem> VOL_CORE = ITEMS.registerSimpleBlockItem(ModBlocks.VOL_CORE);
    public static final DeferredItem<BlockItem> VOL_BLOCK = ITEMS.registerSimpleBlockItem(ModBlocks.VOL_BLOCK);
    public static final DeferredItem<BlockItem> GRUDGE_XP_BLOCK = ITEMS.registerSimpleBlockItem(ModBlocks.GRUDGE_XP_BLOCK);
    public static final DeferredItem<BlockItem> HEAVY_GRUDGE_DECO = ITEMS.registerSimpleBlockItem(ModBlocks.HEAVY_GRUDGE_DECO);
    public static final DeferredItem<BlockItem> FRAME = ITEMS.registerSimpleBlockItem(ModBlocks.FRAME);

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

    public static final DeferredItem<SpawnEggItem> KIRISHIMA_SPAWN_EGG = ITEMS.registerItem("kirishima_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.KIRISHIMA.get()));
    public static final DeferredItem<SpawnEggItem> CARRIER_WO_SPAWN_EGG = ITEMS.registerItem("carrier_wo_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.CARRIER_WO.get()));
    public static final DeferredItem<SpawnEggItem> CARRIER_AKAGI_SPAWN_EGG = ITEMS.registerItem("carrier_akagi_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.CARRIER_AKAGI.get()));
    public static final DeferredItem<SpawnEggItem> CARRIER_KAGA_SPAWN_EGG = ITEMS.registerItem("carrier_kaga_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.CARRIER_KAGA.get()));

    public static final DeferredItem<SpawnEggItem> SUBMARINE_KA_SPAWN_EGG = ITEMS.registerItem("submarine_ka_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.SUBMARINE_KA.get()));
    public static final DeferredItem<SpawnEggItem> SUBMARINE_RO500_SPAWN_EGG = ITEMS.registerItem("submarine_ro500_spawn_egg",
            SpawnEggItem::new, p -> p.spawnEgg(ModEntities.SUBMARINE_RO500.get()));

    /** Marriage Ring: give it to a ship with full bond. */
    public static final DeferredItem<com.deathbelow.shincolle.item.MarriageRingItem> MARRIAGE_RING = ITEMS.registerItem("marriage_ring",
            com.deathbelow.shincolle.item.MarriageRingItem::new, p -> p.stacksTo(1));
    /** Modernization Kit: one random stat point for a ship. */
    public static final DeferredItem<Item> MODERNIZATION_KIT = ITEMS.registerItem("modernization_kit", Item::new, p -> p.stacksTo(16));
    /** Kaitai Hammer: dismantle a ship for materials. */
    public static final DeferredItem<Item> KAITAI_HAMMER = ITEMS.registerItem("kaitai_hammer", Item::new, p -> p.durability(20));
    /** Ship Capsule: carry a ship as an item. */
    public static final DeferredItem<com.deathbelow.shincolle.item.ShipCapsuleItem> SHIP_CAPSULE = ITEMS.registerItem("ship_capsule",
            com.deathbelow.shincolle.item.ShipCapsuleItem::new, p -> p.stacksTo(16).fireResistant());

    // ---- Tools and supplies (original items) ----
    public static final DeferredItem<com.deathbelow.shincolle.item.OwnerPaperItem> OWNER_PAPER = ITEMS.registerItem("owner_paper",
            com.deathbelow.shincolle.item.OwnerPaperItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<Item> TRAINING_BOOK = ITEMS.registerItem("training_book", Item::new, p -> p.stacksTo(16));
    public static final DeferredItem<com.deathbelow.shincolle.item.ShipyardToolItem.InstantConstruction> INSTANT_CONSTRUCTION =
            ITEMS.registerItem("instant_construction_material", com.deathbelow.shincolle.item.ShipyardToolItem.InstantConstruction::new, p -> p);
    public static final DeferredItem<com.deathbelow.shincolle.item.ShipyardToolItem.RecipePaper> RECIPE_PAPER =
            ITEMS.registerItem("recipe_paper", com.deathbelow.shincolle.item.ShipyardToolItem.RecipePaper::new, p -> p.stacksTo(1));
    public static final DeferredItem<com.deathbelow.shincolle.item.TargetWrenchItem> TARGET_WRENCH = ITEMS.registerItem("target_wrench",
            com.deathbelow.shincolle.item.TargetWrenchItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<com.deathbelow.shincolle.item.AdmiralItem> GUIDE_BOOK = ITEMS.registerItem("guide_book",
            p -> new com.deathbelow.shincolle.item.AdmiralItem(p, com.deathbelow.shincolle.client.screen.AdmiralScreen.GUIDE,
                    com.deathbelow.shincolle.client.screen.AdmiralScreen.GUIDE), p -> p.stacksTo(1));
    public static final DeferredItem<com.deathbelow.shincolle.item.AdmiralItem> RADAR = ITEMS.registerItem("radar",
            p -> new com.deathbelow.shincolle.item.AdmiralItem(p, com.deathbelow.shincolle.client.screen.AdmiralScreen.RADAR
                    | com.deathbelow.shincolle.client.screen.AdmiralScreen.SHIPS, com.deathbelow.shincolle.client.screen.AdmiralScreen.RADAR),
            p -> p.stacksTo(1));
    public static final DeferredItem<com.deathbelow.shincolle.item.ShipTankItem> SHIP_TANK = ITEMS.registerItem("ship_tank",
            p -> new com.deathbelow.shincolle.item.ShipTankItem(p, 32), p -> p.stacksTo(1));
    public static final DeferredItem<com.deathbelow.shincolle.item.ShipTankItem> OBSIDIAN_SHIP_TANK = ITEMS.registerItem("obsidian_ship_tank",
            p -> new com.deathbelow.shincolle.item.ShipTankItem(p, 128), p -> p.stacksTo(1));
    public static final DeferredItem<com.deathbelow.shincolle.item.ShipTankItem> ABYSSIUM_SHIP_TANK = ITEMS.registerItem("abyssium_ship_tank",
            p -> new com.deathbelow.shincolle.item.ShipTankItem(p, 512), p -> p.stacksTo(1));
    public static final DeferredItem<com.deathbelow.shincolle.item.ShipTankItem> GRUDGE_SHIP_TANK = ITEMS.registerItem("grudge_ship_tank",
            p -> new com.deathbelow.shincolle.item.ShipTankItem(p, 2048), p -> p.stacksTo(1).fireResistant());
    /** Toy Airplane: a treat for carriers (planes ready again). */
    public static final DeferredItem<Item> TOY_AIRPLANE = ITEMS.registerItem("toy_airplane", Item::new, p -> p.stacksTo(16));
    /** XP Grudge: experience for a ship (and some fuel). */
    public static final DeferredItem<Item> XP_GRUDGE = ITEMS.registerItem("xp_grudge", Item::new, p -> p);

    /** Repair Bucket: right-click a ship (or keep it in her cargo) to repair her. */
    public static final DeferredItem<Item> REPAIR_BUCKET = ITEMS.registerItem("repair_bucket", Item::new, p -> p.stacksTo(16));

    /** The Grudge of Abyssal Goddess: kept in a ship's cargo, saves her once from sinking. */
    public static final DeferredItem<Item> REPAIR_GODDESS = ITEMS.registerItem("repair_goddess", Item::new, p -> p.stacksTo(16));

    /** Combat rations (original six), with the morale each gives. Ships eat them from cargo when tired. */
    public static final String[] RATION_IDS = {"combat_ration_rice_balls", "combat_ration_rice_balls_grudge",
            "combat_ration_rice_ball_xl", "combat_ration_rice_ball_xl_grudge", "combat_ration_ice_cream", "combat_ration_ice_cream_grudge"};
    public static final int[] RATION_MORALE = {1400, 1800, 1600, 2000, 3000, 4000};
    public static final List<DeferredItem<Item>> COMBAT_RATIONS = java.util.Arrays.stream(RATION_IDS)
            .map(id -> ITEMS.registerItem(id, Item::new, p -> p.stacksTo(64))).toList();

    /** Morale from a ration stack, or 0. */
    public static int rationMorale(ItemStack stack) {
        for (int i = 0; i < COMBAT_RATIONS.size(); i++) {
            if (stack.getItem() == COMBAT_RATIONS.get(i).get()) {
                return RATION_MORALE[i];
            }
        }
        return 0;
    }

    /** Wo-Class Command Scepter: holds and commands a fleet of up to 6 ships. */
    public static final DeferredItem<com.deathbelow.shincolle.item.CommandScepterItem> COMMAND_SCEPTER = ITEMS.registerItem(
            "command_scepter", com.deathbelow.shincolle.item.CommandScepterItem::new, p -> p.stacksTo(1));

    /** An owned ship's remains; right-click to redeploy her. */
    public static final DeferredItem<com.deathbelow.shincolle.item.ShipwreckItem> SHIPWRECK = ITEMS.registerItem("shipwreck",
            com.deathbelow.shincolle.item.ShipwreckItem::new, p -> p.stacksTo(1).fireResistant());

    /** Ship equipment, one item per entry in {@link Equipment#ALL}. */
    public static final List<DeferredItem<EquipmentItem>> EQUIPMENT = Equipment.ALL.stream()
            .map(eq -> ITEMS.registerItem(eq.id(), p -> new EquipmentItem(eq, p), p -> p.stacksTo(1)))
            .toList();

    private ModItems() {}
}
