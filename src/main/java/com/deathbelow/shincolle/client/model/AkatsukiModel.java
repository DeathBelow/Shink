package com.deathbelow.shincolle.client.model;

import com.deathbelow.shincolle.client.renderer.ShipRenderState;
import net.minecraft.client.model.geom.ModelPart;

/** Akatsuki: original sit pose from ModelDestroyerAkatsuki (the "bored" pose needs the emotion system). */
public class AkatsukiModel extends HumanoidShipModel {
    private final ModelPart body, butt, skirt01, skirt02, armLeft, armRight, legLeft, legLeft2, legRight, legRight2;
    private final ModelPart head, ahoke, hair01, armLeft2, armRight2;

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
        head = part("head");
        ahoke = part("ahoke");
        hair01 = part("hair01");
        armLeft2 = part("arm_left02");
        armRight2 = part("arm_right02");
    }

    /** Original applyDeadPose: face down with arms stretched forward. */
    @Override
    protected float exhaustedPose(ShipRenderState state) {
        rot(head, 0F, 0F, 0F);
        ahoke.yRot = 0.5236F;
        body.xRot = 1.4F;
        butt.xRot = 0.21F;
        skirt01.xRot = -0.052F;
        skirt02.xRot = -0.052F;
        hair01.xRot = -0.07F;
        offset(hair01, 0, -0.2F, 0);
        rot(armLeft, -2.8F, 0F, 0.7F);
        rot(armRight, -2.8F, 0F, -0.7F);
        armLeft2.zRot = 1.0F;
        armRight2.zRot = -1.0F;
        rot(legLeft, 0.1F, 3.1415F, -0.1F);
        rot(legRight, 0.1F, 3.1415F, 0.1F);
        rot(legLeft2, 0F, 0F, -0.4F);
        rot(legRight2, 0F, 0F, 0.4F);
        return 1.116F; // lowest point on the ground (tools/lowest_point.py; the original's 0.53 floated)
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
