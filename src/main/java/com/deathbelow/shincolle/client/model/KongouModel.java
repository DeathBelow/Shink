package com.deathbelow.shincolle.client.model;

import com.deathbelow.shincolle.client.renderer.ShipRenderState;
import net.minecraft.client.model.geom.ModelPart;

/**
 * Kongou: the original's two sit poses from ModelBBKongou, alternating every 256 ticks
 * (sitting with knees up / kneeling). The "bored" lying pose needs the emotion system.
 */
public class KongouModel extends HumanoidShipModel {
    private final ModelPart head, body, butt, skirt01, skirt02, skirtB01, hair01, hair02;
    private final ModelPart armLeft, armLeft2, armRight, armRight2, legLeft, legLeft2, legRight, legRight2;
    private final ModelPart c2a1, c2a2, c2a3, c2b1, c2b2, c2b3, c2c1, c2c2, c2c3, c2c4, c2c1b, c2c2b, c2c3b, c2c4b, ca03, ca03a;

    public KongouModel(ModelPart root) {
        // Alternate ahoge (ahoke00) is off by default, like the original.
        super(root, 0.45F, 1.79F, "ahoke00");
        head = part("head");
        body = part("body_main");
        butt = part("butt");
        skirt01 = part("skirt01");
        skirt02 = part("skirt02");
        skirtB01 = part("skirt_b01");
        hair01 = part("hair01");
        hair02 = part("hair02");
        armLeft = part("arm_left01");
        armLeft2 = part("arm_left02");
        armRight = part("arm_right01");
        armRight2 = part("arm_right02");
        legLeft = part("leg_left01");
        legLeft2 = part("leg_left02");
        legRight = part("leg_right01");
        legRight2 = part("leg_right02");
        c2a1 = part("cloth02a1"); c2a2 = part("cloth02a2"); c2a3 = part("cloth02a3");
        c2b1 = part("cloth02b1"); c2b2 = part("cloth02b2"); c2b3 = part("cloth02b3");
        c2c1 = part("cloth02c1"); c2c2 = part("cloth02c2"); c2c3 = part("cloth02c3"); c2c4 = part("cloth02c4");
        c2c1b = part("cloth02c1_1"); c2c2b = part("cloth02c2_1"); c2c3b = part("cloth02c3_1"); c2c4b = part("cloth02c4_1");
        ca03 = part("cloth_a03");
        ca03a = part("cloth_a03a");
    }

    @Override
    protected float sitPose(ShipRenderState state) {
        return ((int) state.ageInTicks + state.poseSeed) % 512 > 256 ? kneel() : sit();
    }

    /** Sitting, knees up. */
    private float sit() {
        head.xRot += 0.14F;
        body.xRot = -0.4363F;
        skirt01.xRot = -0.35F;
        skirt02.xRot = -0.19F;
        skirtB01.xRot = -0.12F;
        c2a2.xRot += 0.32F; c2a3.xRot += 0.4F;
        c2b2.xRot += 0.32F; c2b3.xRot += 0.4F;
        c2c1.xRot += 0.45F; c2c2.xRot += 0.1F;
        c2c1b.xRot += 0.45F; c2c2b.xRot += 0.1F;
        ca03.yRot = 1.49F;
        ca03a.yRot = -1.33F;
        armLeft.xRot = -0.3142F;
        armLeft.zRot = 0.3490F;
        armLeft2.zRot = 1.15F;
        armRight.xRot = -0.4363F;
        armRight.zRot = -0.2793F;
        armRight2.zRot = -1.4F;
        legLeft.xRot = -1.3090F;
        legLeft.yRot = 0.3142F;
        legLeft2.xRot = 1.0472F;
        legRight.xRot = -1.7F;
        legRight.yRot = -0.35F;
        legRight.zRot = -0.2618F;
        legRight2.xRot = 0.9F;
        hair01.xRot += 0.12F;
        hair02.xRot += 0.15F;
        return 1.71F; // hips on the ground (computed with tools/lowest_point.py)
    }

    /** Kneeling, legs folded under. */
    private float kneel() {
        float headX = head.xRot;
        head.xRot += 0.1F;
        body.xRot = -0.1F;
        butt.xRot = -0.4F;
        offset(butt, 0, 0, 0.19F);
        skirt01.xRot = -0.35F;
        skirt02.xRot = -0.19F;
        c2a1.xRot = 0.2F;
        c2b1.xRot = 0.2F;
        c2c1.xRot = 1.5F; c2c2.xRot = 0.35F; c2c3.xRot = 0.05F; c2c4.xRot = 0.0F;
        c2c1b.xRot = 1.5F; c2c2b.xRot = 0.35F; c2c3b.xRot = 0.05F; c2c4b.xRot = 0.0F;
        ca03.yRot = 0.2F;
        ca03a.yRot = -0.2F;
        hair01.xRot = 0.21F + headX;
        hair02.xRot = -0.28F + headX;
        rot(armLeft, -1.18F, 0.27F, -0.1F);
        armLeft2.zRot = 0.92F;
        rot(armRight, -1.18F, -0.27F, 0.1F);
        armRight2.zRot = -1.32F;
        rot(legLeft, -2.57F, 0.11F, -0.12F);
        offset(legLeft, 0, 0.25F, -0.2F);
        legLeft2.xRot = 2.75F;
        legLeft2.zRot = 0.02F;
        offset(legLeft2, 0, 0, 0.37F);
        rot(legRight, -2.57F, -0.11F, 0.12F);
        offset(legRight, 0, 0.25F, -0.2F);
        legRight2.xRot = 2.75F;
        legRight2.zRot = -0.02F;
        offset(legRight2, 0, 0, 0.37F);
        return 1.68F; // folded legs on the ground
    }
}
