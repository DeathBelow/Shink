package com.deathbelow.shincolle.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** Ground navigation that also treats the water surface as walkable (same idea as the strider on lava). */
public class ShipNavigation extends GroundPathNavigation {
    public ShipNavigation(Mob mob, Level level) {
        super(mob, level);
        // Plan waypoints at the water surface rather than along the bottom.
        this.setCanFloat(true);
    }

    @Override
    protected PathFinder createPathFinder(int maxVisitedNodes) {
        this.nodeEvaluator = new WalkNodeEvaluator();
        return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
    }

    @Override
    public boolean isStableDestination(BlockPos pos) {
        return this.level.getFluidState(pos).is(FluidTags.WATER) || super.isStableDestination(pos);
    }
}
