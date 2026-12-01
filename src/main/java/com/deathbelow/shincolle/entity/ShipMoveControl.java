package com.deathbelow.shincolle.entity;

import net.minecraft.world.entity.ai.control.MoveControl;

/**
 * Vanilla move control, plus: a target that is (almost) straight above or below counts as reached.
 * Ships are held at the water surface while path targets sit at block level below them; vanilla
 * would keep turning toward the near-zero horizontal offset and spin in place.
 */
public class ShipMoveControl extends MoveControl<ShipEntity> {
    private static final double REACHED_SQR = 0.04; // 0.2 blocks horizontally

    public ShipMoveControl(ShipEntity ship) {
        super(ship);
    }

    @Override
    public void tick() {
        if (this.operation == Operation.MOVE_TO) {
            double dx = this.wantedX - this.mob.getX();
            double dz = this.wantedZ - this.mob.getZ();
            if (dx * dx + dz * dz < REACHED_SQR && this.mob.isNoGravity()) {
                this.setWait();
                this.mob.setZza(0.0F);
                return;
            }
        }
        super.tick();
    }
}
