package com.deathbelow.shincolle.block;

import com.deathbelow.shincolle.item.TargetWrenchItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Waypoint: a small flag. Link waypoints in order with the Target Wrench (sneak + right-click one, then the next);
 * a fleet ordered to guard at a waypoint (Command Scepter) patrols the route. While you hold the wrench or the scepter,
 * a red dotted line shows where each waypoint leads.
 */
public class WaypointBlock extends BaseEntityBlock implements TargetWrenchItem.Linkable {
    private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 14, 11);

    public static final net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.core.Direction> FACING =
            net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

    public WaypointBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** The flag faces you when placed. */
    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getClockWise());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WaypointBlockEntity(pos, state);
    }

    @Override
    public Component linkTo(Level level, BlockPos self, BlockPos target) {
        if (!(level.getBlockEntity(self) instanceof WaypointBlockEntity wp)) {
            return null;
        }
        if (level.getBlockEntity(target) instanceof CraneBlockEntity) {
            wp.setCrane(target);
            return Component.translatable("message.shincolle.waypoint.crane");
        }
        if (!(level.getBlockEntity(target) instanceof WaypointBlockEntity)) {
            if (level.getBlockEntity(target) instanceof net.minecraft.world.Container) {
                wp.setWork(target);
                return Component.translatable("message.shincolle.waypoint.work", level.getBlockState(target).getBlock().getName());
            }
            return null;
        }
        wp.setNext(target);
        return Component.translatable("message.shincolle.waypoint.linked", target.getX(), target.getY(), target.getZ());
    }

    private static final DustParticleOptions RED = new DustParticleOptions(0xE02020, 0.8F);
    private static final DustParticleOptions GREEN = new DustParticleOptions(0x30D040, 0.8F);
    private static final DustParticleOptions YELLOW = new DustParticleOptions(0xF0D020, 0.8F);

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!com.deathbelow.shincolle.client.ClientHooks.holdingFleetTool()) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof WaypointBlockEntity c && c.getCrane() != null && random.nextInt(2) == 0) {
            BlockPos n = c.getCrane();
            double t = random.nextDouble();
            level.addParticle(YELLOW, pos.getX() + 0.5 + (n.getX() - pos.getX()) * t, pos.getY() + 0.6 + (n.getY() - pos.getY()) * t,
                    pos.getZ() + 0.5 + (n.getZ() - pos.getZ()) * t, 0, 0, 0);
        }
        if (level.getBlockEntity(pos) instanceof WaypointBlockEntity w && w.getWork() != null && random.nextInt(2) == 0) {
            BlockPos n = w.getWork();
            double t = random.nextDouble();
            level.addParticle(GREEN, pos.getX() + 0.5 + (n.getX() - pos.getX()) * t, pos.getY() + 0.6 + (n.getY() - pos.getY()) * t,
                    pos.getZ() + 0.5 + (n.getZ() - pos.getZ()) * t, 0, 0, 0);
        }
        if (level.getBlockEntity(pos) instanceof WaypointBlockEntity wp && wp.getNext() != null) {
            BlockPos n = wp.getNext();
            double dx = n.getX() - pos.getX(), dy = n.getY() - pos.getY(), dz = n.getZ() - pos.getZ();
            int steps = (int) Math.min(64, Math.sqrt(dx * dx + dy * dy + dz * dz) * 1.5);
            for (int i = 0; i < steps; i++) {
                double t = (i + random.nextDouble()) / steps;
                level.addParticle(RED, pos.getX() + 0.5 + dx * t, pos.getY() + 0.6 + dy * t, pos.getZ() + 0.5 + dz * t, 0, 0, 0);
            }
        }
    }
}
