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
            // Any other block: the far corner of a mining area (linking the same block again clears it).
            if (target.equals(wp.getMineCorner())) {
                wp.setMineCorner(null);
                return Component.translatable("message.shincolle.waypoint.mine_cleared");
            }
            int sx = Math.abs(target.getX() - self.getX()) + 1, sy = Math.abs(target.getY() - self.getY()) + 1,
                    sz = Math.abs(target.getZ() - self.getZ()) + 1;
            if (Math.max(sx, Math.max(sy, sz)) > com.deathbelow.shincolle.entity.ShipWork.MAX_AREA) {
                return Component.translatable("message.shincolle.waypoint.mine_too_big", com.deathbelow.shincolle.entity.ShipWork.MAX_AREA);
            }
            wp.setMineCorner(target);
            return Component.translatable("message.shincolle.waypoint.mine", sx, sy, sz);
        }
        wp.setNext(target);
        return Component.translatable("message.shincolle.waypoint.linked", target.getX(), target.getY(), target.getZ());
    }

    private static final DustParticleOptions RED = new DustParticleOptions(0xE02020, 0.8F);
    private static final DustParticleOptions ORANGE = new DustParticleOptions(0xF08020, 0.8F);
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
        if (level.getBlockEntity(pos) instanceof WaypointBlockEntity m && m.getMineCorner() != null) {
            // Mining area: sparks along the box edges
            BlockPos c = m.getMineCorner();
            double x0 = Math.min(pos.getX(), c.getX()), y0 = Math.min(pos.getY(), c.getY()), z0 = Math.min(pos.getZ(), c.getZ());
            double x1 = Math.max(pos.getX(), c.getX()) + 1, y1 = Math.max(pos.getY(), c.getY()) + 1, z1 = Math.max(pos.getZ(), c.getZ()) + 1;
            for (int i = 0; i < 6; i++) {
                double t = random.nextDouble();
                boolean a = random.nextBoolean(), b = random.nextBoolean();
                double x, y, z;
                switch (random.nextInt(3)) {
                    case 0 -> { x = x0 + (x1 - x0) * t; y = a ? y0 : y1; z = b ? z0 : z1; }
                    case 1 -> { x = a ? x0 : x1; y = y0 + (y1 - y0) * t; z = b ? z0 : z1; }
                    default -> { x = a ? x0 : x1; y = b ? y0 : y1; z = z0 + (z1 - z0) * t; }
                }
                level.addParticle(ORANGE, x, y, z, 0, 0, 0);
            }
        } else if (level.getBlockEntity(pos) instanceof WaypointBlockEntity t && t.getNext() == null && random.nextInt(3) == 0) {
            // No area: show the tunnel direction (where you faced when placing it)
            net.minecraft.core.Direction d = state.getValue(FACING).getCounterClockWise();
            double k = 1 + random.nextDouble() * 3;
            level.addParticle(ORANGE, pos.getX() + 0.5 + d.getStepX() * k, pos.getY() + 0.5, pos.getZ() + 0.5 + d.getStepZ() * k, 0, 0, 0);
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
