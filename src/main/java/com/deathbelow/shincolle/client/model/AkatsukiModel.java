package com.deathbelow.shincolle.client.model;

import com.deathbelow.shincolle.client.renderer.ShipRenderState;
import net.minecraft.client.model.geom.ModelPart;

/** Akatsuki: original sit pose from ModelDestroyerAkatsuki (the "bored" pose needs the emotion system). */
public class AkatsukiModel extends HumanoidShipModel {
    private final ModelPart body, butt, skirt01, skirt02, armLeft, armRight, legLeft, legLeft2, legRight, legRight2;

    public AkatsukiModel(ModelPart root) {
        super(root, 0.4F, 2.28F);
        body = part("body_main");
        butt = part("butt");
        skirt01 = part("skirt01");
        skirt02 = part("skirt02");
        armLeft = part("arm_left01");
        armRight = part("arm_right01");
        legLeft = part("leg_left01");
        legLeft2 = part("leg_left02");
        legRight = part("leg_right01");
        legRight2 = part("leg_right02");
    }

    @Override
    protected float sitPose(ShipRenderState state) {
        body.xRot = -0.25F;
        butt.xRot = -0.2F;
        offset(butt, 0, -0.1F, 0);
        skirt01.xRot = -0.07F;
        offset(skirt01, 0, -0.1F, 0);
        skirt02.xRot = -0.16F;
        offset(skirt02, 0, -0.15F, 0);
        armLeft.xRot = 0.35F;
        armLeft.zRot = -0.2618F;
        armRight.xRot = 0.35F;
        armRight.zRot = 0.2618F;
        rot(legLeft, -0.9F, 0F, -0.14F);
        rot(legLeft2, 1.2217F, 1.2217F, -1.0472F);
        offset(legLeft2, 0.32F, 0.05F, 0.35F);
        rot(legRight, -0.9F, 0F, 0.14F);
        rot(legRight2, 1.2217F, -1.2217F, 1.0472F);
        offset(legRight2, -0.32F, 0.05F, 0.35F);
        return 1.40F; // hips on the ground (the anchor sinks into it)
    }
}
