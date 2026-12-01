package com.deathbelow.shincolle.block;

import com.deathbelow.shincolle.ShinColle;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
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

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SmallShipyardBlockEntity>> SMALL_SHIPYARD_BE =
            BLOCK_ENTITIES.register("small_shipyard",
                    () -> new BlockEntityType<>(SmallShipyardBlockEntity::new, SMALL_SHIPYARD.get()));

    private ModBlocks() {}
}
