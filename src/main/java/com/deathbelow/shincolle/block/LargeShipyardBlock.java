package com.deathbelow.shincolle.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Heavy Grudge Block: the core of the Large Shipyard (original multiblock).
 * Structure, with this block on top:
 * <pre>
 *   top (y+0):       . . .      middle (y-1):  P . P     bottom (y-2):  P P P
 *                    . H .                     . . .                    P P P
 *                    . . .                     P . P                    P P P
 * </pre>
 * P = Polymetal Block, H = this block. Right-click it to open the shipyard.
 */
public class LargeShipyardBlock extends BaseEntityBlock {
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public LargeShipyardBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    /** True when the polymetal frame under this block is complete. */
    public static boolean isStructureValid(Level level, BlockPos core) {
        Block poly = ModBlocks.POLYMETAL_BLOCK.get();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!level.getBlockState(core.offset(dx, -2, dz)).is(poly)) {
                    return false;
                }
                boolean corner = dx != 0 && dz != 0;
                if (corner && !level.getBlockState(core.offset(dx, -1, dz)).is(poly)) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LargeShipyardBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, ModBlocks.LARGE_SHIPYARD_BE.get(), LargeShipyardBlockEntity::serverTick);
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
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof LargeShipyardBlockEntity yard) {
            if (isStructureValid(level, pos)) {
                player.openMenu(yard);
            } else {
                player.sendSystemMessage(Component.translatable("message.shincolle.large_shipyard.incomplete"));
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Smoke rising from the frame's corners while building. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ACTIVE)) {
            return;
        }
        int dx = random.nextBoolean() ? -1 : 1, dz = random.nextBoolean() ? -1 : 1;
        level.addParticle(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5 + dx, pos.getY() + 0.1, pos.getZ() + 0.5 + dz, 0.0, 0.03, 0.0);
        level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 0.0, 0.02, 0.0);
    }
}
