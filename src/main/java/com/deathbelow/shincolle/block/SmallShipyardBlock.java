package com.deathbelow.shincolle.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Small Shipyard: turns Grudge, Abyssium, ammo and Polymetal (+ furnace fuel) into a ship. */
public class SmallShipyardBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public SmallShipyardBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SmallShipyardBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, ModBlocks.SMALL_SHIPYARD_BE.get(), SmallShipyardBlockEntity::serverTick);
    }

    // Original chimney smoke positions (block-relative, for a north-facing vent).
    private static final double[][] CHIMNEYS = {{0.72, 1.1, 0.55}, {0.22, 0.8, 0.7}, {0.47, 0.6, 0.25}};

    /** Furnace-style smoke from the chimneys while building, like the original. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ACTIVE)) {
            return;
        }
        Direction facing = state.getValue(FACING);
        // Original pattern: each tick two of the three chimneys smoke; the main one puffs higher.
        switch (random.nextInt(3)) {
            case 0 -> { puff(level, pos, facing, 0, 3); puff(level, pos, facing, 2, 2); }
            case 1 -> { puff(level, pos, facing, 0, 3); puff(level, pos, facing, 1, 2); }
            default -> { puff(level, pos, facing, 1, 2); puff(level, pos, facing, 2, 2); }
        }
    }

    private static void puff(Level level, BlockPos pos, Direction facing, int chimney, int count) {
        double x = CHIMNEYS[chimney][0], y = CHIMNEYS[chimney][1], z = CHIMNEYS[chimney][2];
        double rx, rz;
        switch (facing) {
            case EAST -> { rx = 1 - z; rz = x; }
            case SOUTH -> { rx = 1 - x; rz = 1 - z; }
            case WEST -> { rx = z; rz = 1 - x; }
            default -> { rx = x; rz = z; }
        }
        for (int i = 0; i < count; i++) {
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + rx, pos.getY() + y + i * 0.1, pos.getZ() + rz,
                    0.0, i * 0.005, 0.0);
        }
    }

    /** Shipyard tools (Instant Construction Material, Recipe Paper) act on the shipyard instead of opening it. */
    @Override
    protected InteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof com.deathbelow.shincolle.item.ShipyardToolItem) {
            return InteractionResult.PASS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof SmallShipyardBlockEntity shipyard) {
            player.openMenu(shipyard);
        }
        return InteractionResult.SUCCESS;
    }
}
