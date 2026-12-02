package com.deathbelow.shincolle.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;

/** Carrier aircraft (original ModelAirplane / ModelAirplaneZero / ModelAirplaneT / ModelTakoyaki): body follows the flight pitch. */
public class AircraftModel extends EntityModel<LivingEntityRenderState> {
    private final float scale, offsetY;
    private final ModelPart body, glow;
    private final ModelPart propeller;

    public AircraftModel(ModelPart root, float scale, float offsetY) {
        super(root, RenderTypes::entityCutout);
        this.scale = scale;
        this.offsetY = offsetY;
        var lookup = root.createPartLookup();
        this.body = lookup.apply("body_main");
        this.glow = lookup.apply("glow_body_main");
        this.propeller = lookup.apply("propeller");
        for (String n : new String[] {"face0", "face1", "face2", "face3", "face4", "mouth0", "mouth1", "mouth2", "flush0", "flush1"}) {
            ModelPart p = lookup.apply(n);
            if (p != null) {
                p.visible = false;
            }
        }
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        super.setupAnim(state);
        root.xScale = root.yScale = root.zScale = scale;
        root.y = scale * offsetY * 16.0F;
        body.xRot = state.xRot * Mth.DEG_TO_RAD;
        if (glow != null) {
            glow.xRot = body.xRot;
        }
        if (propeller != null) {
            propeller.zRot = state.ageInTicks * 1.5F;
        }
    }
}
