package com.deathbelow.shincolle.client.model;

import com.deathbelow.shincolle.client.renderer.ShipRenderState;
import net.minecraft.client.model.geom.ModelPart;

/**
 * Shared poses for the Akatsuki-class sisters (Hibiki, Ikazuchi, Inazuma), from their original models.
 * They share Akatsuki's body; each picks a sitting style. Heights from tools/lowest_point.py.
 */
public class Dd6Model extends HumanoidShipModel {
    /** How she sits: legs splayed out front (like Akatsuki) or kneeling (seiza). */
    public enum Sit { SPLAYED, KNEELING }

    private final Sit sit;
    private final float deadBody, deadOffset;
    private final ModelPart head, body, butt, skirt01, skirt02, ahoke, armLeft, armLeft2, armRight, armRight2,
            legLeft, legLeft2, legRight, legRight2;

    /**
     * @param deadBody   body tilt in the exhausted pose (Hibiki 1.4, Ikazuchi/Inazuma 1.55)
     * @param deadOffset ground offset for that pose
     */
    public Dd6Model(ModelPart root, Sit sit, float deadBody, float deadOffset, String... hidden) {
        super(root, 0.4F, 2.28F, hidden);
        this.sit = sit;
        this.deadBody = deadBody;
        this.deadOffset = deadOffset;
        head = part("head");
        body = part("body_main");
        butt = part("butt");
        skirt01 = part("skirt01");
        skirt02 = part("skirt02");
        ahoke = part("ahoke");
        armLeft = part("arm_left01");
        armLeft2 = part("arm_left02");
        armRight = part("arm_right01");
        armRight2 = part("arm_right02");
        legLeft = part("leg_left01");
        legLeft2 = part("leg_left02");
        legRight = part("leg_right01");
        legRight2 = part("leg_right02");
    }

    @Override
    protected float sitPose(ShipRenderState state) {
        head.xRot -= 0.1F;
        butt.xRot = -0.2F;
        offset(butt, 0, -0.1F, 0);
        if (sit == Sit.KNEELING) {
            body.xRot = 0F;
            skirt01.xRot = -0.07F;
            offset(skirt01, 0, -0.05F, 0);
            skirt02.xRot = -0.16F;
            offset(skirt02, 0, -0.08F, 0);
            rot(armLeft, -0.4F, 0F, 0.15F);
            rot(armRight, -0.4F, 0F, -0.15F);
            rot(legLeft, -0.65F, 0.15F, 0F);
            rot(legLeft2, 2.45F, 0F, 0.0175F);
            offset(legLeft2, 0, 0, 0.375F);
            rot(legRight, -0.65F, -0.15F, 0F);
            rot(legRight2, 2.45F, 0F, -0.0175F);
            offset(legRight2, 0, 0, 0.375F);
            return 0.90F; // knees and shins on the ground
        }
        body.xRot = -0.25F;
        skirt01.xRot = -0.07F;
        offset(skirt01, 0, -0.1F, 0);
        skirt02.xRot = -0.16F;
        offset(skirt02, 0, -0.15F, 0);
        rot(armLeft, 0.3F, 0F, -0.2618F);
        rot(armRight, 0.3F, 0F, 0.2618F);
        rot(legLeft, -0.9F, 0F, -0.14F);
        rot(legLeft2, 1.2217F, 1.2217F, -1.0472F);
        offset(legLeft2, 0.32F, 0.05F, 0.35F);
        rot(legRight, -0.9F, 0F, 0.14F);
        rot(legRight2, 1.2217F, -1.2217F, 1.0472F);
        offset(legRight2, -0.32F, 0.05F, 0.35F);
        return 1.40F; // same as Akatsuki: hips on the ground
    }

    @Override
    protected float exhaustedPose(ShipRenderState state) {
        rot(head, 0F, 0F, 0F);
        ahoke.yRot = 0.5236F;
        body.xRot = deadBody;
        butt.xRot = 0.21F;
        skirt01.xRot = -0.052F;
        skirt02.xRot = -0.052F;
        if (deadBody < 1.5F) {
            // Hibiki: like Akatsuki, arms out, legs turned
            rot(armLeft, -2.8F, 0F, 0.7F);
            rot(armRight, -2.8F, 0F, -0.7F);
            armLeft2.zRot = 1.0F;
            armRight2.zRot = -1.0F;
            rot(legLeft, 0.1F, 3.1415F, -0.1F);
            rot(legRight, 0.1F, 3.1415F, 0.1F);
            rot(legLeft2, 0F, 0F, -0.4F);
            rot(legRight2, 0F, 0F, 0.4F);
        } else {
            rot(armLeft, -3F, 0F, 0.3F);
            rot(armRight, -3F, 0F, -0.3F);
            rot(legLeft, -0.2618F, 0F, 0.03F);
            rot(legRight, -0.2618F, 0F, -0.03F);
        }
        return deadOffset;
    }
}
