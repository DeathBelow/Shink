package com.deathbelow.shincolle.client.renderer;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Render state for ships: vanilla living-entity data plus ship-specific flags. */
public class ShipRenderState extends LivingEntityRenderState {
    public boolean sitting;
    /** Owned ship out of fuel (Grudge): collapses into the original's exhausted pose. */
    public boolean noFuel;
    /** Submarine standing on the water: drawn sunk a little. */
    public boolean submerged;
    /** On the water: gentle bobbing (original hover). */
    public boolean onWater;
    /** Per-ship offset for idle/pose cycles, so ships don't all switch poses in sync. */
    public int poseSeed;
}
