package com.deathbelow.shincolle.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Admiral's Desk: right-click for the guide, the radar and your ship list. */
public class DeskBlock extends HorizontalDirectionalBlock {
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 12, 0, 16, 16, 16), Block.box(1, 0, 1, 4, 12, 15),
            Block.box(12, 0, 1, 15, 12, 15));

    public DeskBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    private static final java.util.Map<BlockPos, Long> LAST_WARNING = new java.util.HashMap<>();

    /** A "!" rises over the desk while one of your ships is out of ammo, grudge or patience (details on the Ships tab). */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource random) {
        // One "!" at a time per desk, however many ships need something.
        long now = level.getGameTime();
        Long last = LAST_WARNING.get(pos);
        if (last != null && now - last < 60 && now >= last) {
            return;
        }
        if (com.deathbelow.shincolle.client.ClientHooks.anyShipInTrouble()) {
            LAST_WARNING.put(pos.immutable(), now);
            level.addParticle(com.deathbelow.shincolle.ModParticles.EXCLAIM.get(), pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5, 0, 0, 0);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            com.deathbelow.shincolle.client.screen.AdmiralScreen.open(
                    com.deathbelow.shincolle.client.screen.AdmiralScreen.GUIDE | com.deathbelow.shincolle.client.screen.AdmiralScreen.RADAR
                            | com.deathbelow.shincolle.client.screen.AdmiralScreen.SHIPS,
                    com.deathbelow.shincolle.client.screen.AdmiralScreen.SHIPS);
        }
        return InteractionResult.SUCCESS;
    }
}
