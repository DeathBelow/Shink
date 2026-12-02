package com.deathbelow.shincolle.client.model;

import com.deathbelow.shincolle.client.renderer.ShipRenderState;
import net.minecraft.client.model.geom.ModelPart;

/**
 * Submarines (original ModelSubmKa / ModelSubmRo500): generic humanoid poses; optional looks hidden.
 * On the water they're drawn sunk a little, so Ro-500's float ring sits just above the surface.
 */
public class SubmarineModel extends HumanoidShipModel {
    private final float sink;
    /** Sitting on the water: sunk so the back of the float ring rests on the surface. */
    private static final float SIT_SINK = 0.3F;

    public SubmarineModel(ModelPart root, float scale, float offsetY, float sinkBlocks, String... hidden) {
        super(root, scale, offsetY, hidden);
        this.sink = sinkBlocks;
    }

    @Override
    public void setupAnim(ShipRenderState state) {
        super.setupAnim(state);
        if (state.submerged) {
            root.y += sink * 16.0F;
        } else if (state.sitting && state.onWater && !state.noFuel) {
            root.y += SIT_SINK * 16.0F;
        }
    }
}
