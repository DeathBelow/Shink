package com.deathbelow.shincolle.block;

import com.deathbelow.shincolle.ShinColle;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ShinColle.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ShinColle.MOD_ID);

    public static final DeferredBlock<SmallShipyardBlock> SMALL_SHIPYARD = BLOCKS.registerBlock("small_shipyard",
            SmallShipyardBlock::new,
            p -> p.mapColor(MapColor.COLOR_GRAY).strength(3.5F).requiresCorrectToolForDrops().noOcclusion()
                    .lightLevel(state -> state.getValue(SmallShipyardBlock.ACTIVE) ? 10 : 0));

    // ---- Materials (original blocks) ----
    /** Underground veins; drops 1-2 Polymetallic Nodules + 1-4 XP (Silk Touch: the ore). */
    public static final DeferredBlock<DropExperienceBlock> POLYMETAL_ORE = BLOCKS.registerBlock("polymetal_ore",
            props -> new DropExperienceBlock(UniformInt.of(1, 4), props),
            p -> p.mapColor(MapColor.STONE).strength(3.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    /** Ocean-floor patches; crafts into 4 nodules. */
    public static final DeferredBlock<Block> POLYMETAL_GRAVEL = BLOCKS.registerSimpleBlock("polymetal_gravel",
            p -> p.mapColor(MapColor.COLOR_GRAY).strength(0.6F).sound(SoundType.GRAVEL));
    public static final DeferredBlock<Block> POLYMETAL_BLOCK = BLOCKS.registerSimpleBlock("polymetal_block",
            p -> p.mapColor(MapColor.COLOR_GRAY).strength(5.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL));
    public static final DeferredBlock<Block> ABYSSIUM_BLOCK = BLOCKS.registerSimpleBlock("abyssium_block",
            p -> p.mapColor(MapColor.COLOR_RED).strength(5.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL));
    public static final DeferredBlock<Block> GRUDGE_BLOCK = BLOCKS.registerSimpleBlock("grudge_block",
            p -> p.mapColor(MapColor.COLOR_BLACK).strength(1.5F).sound(SoundType.SAND));

    /** Heavy Grudge Block: core of the Large Shipyard multiblock. */
    public static final DeferredBlock<LargeShipyardBlock> HEAVY_GRUDGE_BLOCK = BLOCKS.registerBlock("heavy_grudge_block",
            LargeShipyardBlock::new,
            p -> p.mapColor(MapColor.COLOR_BLACK).strength(5.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(LargeShipyardBlock.ACTIVE) ? 12 : 4));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LargeShipyardBlockEntity>> LARGE_SHIPYARD_BE =
            BLOCK_ENTITIES.register("large_shipyard",
                    () -> new BlockEntityType<>(LargeShipyardBlockEntity::new, HEAVY_GRUDGE_BLOCK.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SmallShipyardBlockEntity>> SMALL_SHIPYARD_BE =
            BLOCK_ENTITIES.register("small_shipyard",
                    () -> new BlockEntityType<>(SmallShipyardBlockEntity::new, SMALL_SHIPYARD.get()));

    // ---- Original utility and decoration blocks ----
    public static final DeferredBlock<CraneBlock> CRANE = BLOCKS.registerBlock("crane", CraneBlock::new,
            p -> p.mapColor(MapColor.COLOR_GRAY).strength(3.5F).requiresCorrectToolForDrops().sound(SoundType.METAL));
    public static final DeferredBlock<DeskBlock> ADMIRAL_DESK = BLOCKS.registerBlock("admiral_desk", DeskBlock::new,
            p -> p.mapColor(MapColor.COLOR_BLACK).strength(3.0F).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<WaypointBlock> WAYPOINT = BLOCKS.registerBlock("waypoint", WaypointBlock::new,
            p -> p.mapColor(MapColor.COLOR_RED).strength(0.2F).noCollision().noOcclusion());
    public static final DeferredBlock<VolCoreBlock> VOL_CORE = BLOCKS.registerBlock("vol_core", VolCoreBlock::new,
            p -> p.mapColor(MapColor.COLOR_ORANGE).strength(6.0F).requiresCorrectToolForDrops()
                    .lightLevel(state -> state.getValue(VolCoreBlock.ACTIVE) ? 15 : 7));
    public static final DeferredBlock<Block> VOL_BLOCK = BLOCKS.registerSimpleBlock("vol_block",
            p -> p.mapColor(MapColor.COLOR_ORANGE).strength(3.0F).requiresCorrectToolForDrops().lightLevel(state -> 15));
    public static final DeferredBlock<Block> GRUDGE_XP_BLOCK = BLOCKS.registerSimpleBlock("grudge_xp_block",
            p -> p.mapColor(MapColor.COLOR_GREEN).strength(1.0F).sound(SoundType.SAND).lightLevel(state -> 15).noOcclusion());
    public static final DeferredBlock<Block> HEAVY_GRUDGE_DECO = BLOCKS.registerSimpleBlock("heavy_grudge_deco",
            p -> p.mapColor(MapColor.COLOR_BLACK).strength(3.0F).requiresCorrectToolForDrops().sound(SoundType.METAL).lightLevel(state -> 15));
    /** Frame: a see-through climbable frame (like scaffolding, but you climb inside it like vines). */
    public static final DeferredBlock<Block> FRAME = BLOCKS.registerSimpleBlock("frame",
            p -> p.mapColor(MapColor.METAL).strength(0.1F).noCollision().noOcclusion().sound(SoundType.METAL));

    /** Operations Table: runs a Frame-outlined work area. */
    public static final DeferredBlock<OpsTableBlock> OPS_TABLE = BLOCKS.registerBlock("ops_table", OpsTableBlock::new,
            p -> p.mapColor(MapColor.METAL).strength(3.0F).requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OpsTableBlockEntity>> OPS_TABLE_BE =
            BLOCK_ENTITIES.register("ops_table", () -> new BlockEntityType<>(OpsTableBlockEntity::new, OPS_TABLE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CraneBlockEntity>> CRANE_BE =
            BLOCK_ENTITIES.register("crane", () -> new BlockEntityType<>(CraneBlockEntity::new, CRANE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WaypointBlockEntity>> WAYPOINT_BE =
            BLOCK_ENTITIES.register("waypoint", () -> new BlockEntityType<>(WaypointBlockEntity::new, WAYPOINT.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VolCoreBlockEntity>> VOL_CORE_BE =
            BLOCK_ENTITIES.register("vol_core", () -> new BlockEntityType<>(VolCoreBlockEntity::new, VOL_CORE.get()));

    private ModBlocks() {}
}
