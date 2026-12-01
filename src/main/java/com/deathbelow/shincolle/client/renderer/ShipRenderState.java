package com.deathbelow.shincolle.client.renderer;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Render state for ships: vanilla living-entity data plus ship-specific flags. */
public class ShipRenderState extends LivingEntityRenderState {
    public boolean sitting;
}
