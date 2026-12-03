package com.deathbelow.shincolle.client.model;

import com.deathbelow.shincolle.client.renderer.ShipRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Kongou: the original's two sit poses from ModelBBKongou, alternating every 256 ticks
 * (sitting with knees up / kneeling). The "bored" lying pose needs the emotion system.
 */
public class KongouModel extends HumanoidShipModel {
    private final ModelPart head, body, butt, skirt01, skirt02, skirtB01, hair01, hair02;
    private final ModelPart armLeft, armLeft2, armRight, armRight2, legLeft, legLeft2, legRight, legRight2;
    private final ModelPart ahoke0, ahoke1, ahoke2, ahoke3, ahoke4, boobL, boobR, clothB01;
    private final ModelPart equipBase;
    private boolean hideEquip;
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
        ahoke0 = part("ahoke00"); ahoke1 = part("ahoke01"); ahoke2 = part("ahoke02");
        ahoke3 = part("ahoke03"); ahoke4 = part("ahoke04");
        boobL = part("boob_l"); boobR = part("boob_r");
        clothB01 = part("cloth_b01");
        ca03 = part("cloth_a03");
        ca03a = part("cloth_a03a");
        equipBase = part("equip_base");
    }

    /** Original applyDeadPose: face down, rigging off. */
    @Override
    protected float exhaustedPose(ShipRenderState state) {
        rot(head, 0F, 0F, 0F);
        body.xRot = 1.4F;
        butt.xRot = 0.21F;
        boobL.xRot = -0.8F;
        boobR.xRot = -0.8F;
        clothB01.xRot = 0.96F;
        skirt01.xRot = -0.087F;
        skirt02.xRot = -0.087F;
        skirtB01.xRot = 0.087F;
        ca03.yRot = 0F;
        ca03a.yRot = 0F;
        c2a1.xRot = -0.5585F;
        c2b1.xRot = -0.5585F;
        c2c1.xRot = 0.6283F;
        c2c1b.xRot = 0.6283F;
        c2c2.xRot = -0.7854F;
        c2c2b.xRot = -0.7854F;
        c2c3.xRot = -0.1396F;
        c2c3b.xRot = -0.1396F;
        c2c4.xRot = 0F;
        c2c4b.xRot = 0F;
        c2a2.xRot = 0.1745F;
        c2b2.xRot = 0.1745F;
        c2a3.xRot = 0F;
        c2b3.xRot = 0F;
        rot(ahoke0, 0.6632F, 0.523F, 0F);
        ahoke1.xRot = 2.7F;
        ahoke2.xRot = 1.22F;
        ahoke3.xRot = 1.48F;
        ahoke4.xRot = 0.96F;
        rot(hair01, 0.1F, 0F, 0F);
        rot(hair02, -0.3F, 0F, 0F);
        rot(armLeft, -2.8F, 0.1F, 0.84F);
        armLeft2.xRot = 0F;
        armLeft2.zRot = 1.0F;
        rot(armRight, 0F, 0F, 0.2F);
        armRight2.xRot = 0F;
        armRight2.zRot = 0F;
        rot(legLeft, -0.12F, 0F, -0.05F);
        rot(legLeft2, 0F, 0F, 0F);
        rot(legRight, -0.12F, 0F, 0.26F);
        rot(legRight2, 0F, 0F, -0.4F);
        return 1.79F; // lowest point on the ground (tools/lowest_point.py; the original's 0.7 floated)
    }

    @Override
    public void setupAnim(ShipRenderState state) {
        hideEquip = false;
        super.setupAnim(state);
        equipBase.visible = !state.noFuel && !hideEquip;
    }

    /** Original ModelBBKongou.applyNormalPose: idle sway of hair, ahoge and the cloth chain, walk swing. */
    @Override
    protected void idleAndWalk(ShipRenderState state) {
        float f = state.walkAnimationPos;
        float f1 = Math.min(state.walkAnimationSpeed, 1.0F);
        float f2 = state.ageInTicks;
        float angleX = Mth.cos(f2 * 0.08F + f * 0.25F);
        float angleX1 = Mth.cos(f2 * 0.1F + 0.35F + f * 0.5F);
        float angleX2 = Mth.cos(f2 * 0.1F + 0.70F + f * 0.5F);
        float angleX3 = Mth.cos(f2 * 0.1F + 1.05F + f * 0.5F);
        float angleX4 = Mth.cos(f2 * 0.1F + 1.40F + f * 0.5F);
        float angleAdd1 = Mth.cos(f * 0.7F) * f1;
        float angleAdd2 = Mth.cos(f * 0.7F + Mth.PI) * f1;

        head.xRot = state.xRot * 0.014F;
        head.yRot = state.yRot * 0.01F;
        ahoke0.xRot = angleX2 * 0.05F + 0.66F;
        ahoke0.yRot = -angleX * 0.15F + 0.53F;
        ahoke1.xRot = -angleX1 * 0.09F + 2.7F;
        ahoke2.xRot = angleX2 * 0.15F + 1.22F;
        ahoke3.xRot = -angleX3 * 0.10F + 1.48F;
        ahoke4.xRot = -angleX4 * 0.10F + 0.96F;
        boobL.xRot = angleX * 0.06F - 0.8F;
        boobR.xRot = angleX * 0.06F - 0.8F;
        clothB01.xRot = 0.96F - angleX * 0.08F;
        rot(body, -0.1047F, 0F, 0F);
        butt.xRot = 0.35F;
        skirt01.xRot = -0.087F;
        skirt02.xRot = -0.087F;
        hair01.xRot = angleX * 0.03F + 0.26F;
        hair01.zRot = 0F;
        hair02.xRot = -angleX1 * 0.04F - 0.17F;
        hair02.zRot = 0F;
        ca03.yRot = 0F;
        ca03a.yRot = 0F;
        skirtB01.xRot = 0.087F;
        c2a1.xRot = -0.5585F;
        c2b1.xRot = -0.5585F;
        c2c1.xRot = 0.6283F;
        c2c1b.xRot = 0.6283F;
        c2c2.xRot = -0.7854F;
        c2c2b.xRot = -0.7854F;
        c2c3.xRot = -0.1396F + angleX1 * 0.06F;
        c2c3b.xRot = -0.1396F + angleX1 * 0.06F;
        c2c4.xRot = -angleX2 * 0.06F;
        c2c4b.xRot = -angleX2 * 0.06F;
        c2a2.xRot = 0.12F + angleX1 * 0.06F;
        c2b2.xRot = 0.12F + angleX1 * 0.06F;
        c2a3.xRot = -angleX2 * 0.06F;
        c2b3.xRot = -angleX2 * 0.06F;
        rot(armLeft, angleAdd2 * 0.25F + 0.3F, 0F, angleX * 0.03F - 0.25F);
        rot(armLeft2, 0F, armLeft2.yRot, 0F);
        rot(armRight, angleAdd1 * 0.25F - 0.087F, 0F, -angleX * 0.03F + 0.25F);
        rot(armRight2, 0F, armRight2.yRot, 0F);
        rot(legLeft, angleAdd1 * 0.3F - 0.28F, 0F, 0.0873F);
        rot(legLeft2, 0F, 0F, 0F);
        rot(legRight, angleAdd2 * 0.3F - 0.21F, 0F, -0.0873F);
        rot(legRight2, 0F, 0F, 0F);
    }

    @Override
    protected float sitPose(ShipRenderState state) {
        // Original: cross-legged, then hugging her knees, or leaning far back when bored.
        int phase = (((int) state.ageInTicks + state.poseSeed) % 768) / 256;
        return phase == 0 ? sit() : phase == 1 ? kneel() : leanBack();
    }

    /** Sitting cross-legged; original height is correct (the back cloth rests on the ground). */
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
        return 0.925F; // the bottom leg touches the ground (computed with tools/lowest_point.py)
    }

    /** Hugging her knees (arms forward, legs folded). */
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
        return 1.655F; // her lowest leg on the ground (the dress hem may touch the floor; it used to hold her up)
    }

    /** Original bored sit: leaning far back on her hands, legs out. */
    private float leanBack() {
        rot(head, -0.35F, 0F, head.zRot);
        body.xRot = -1.6F;
        rot(armLeft, 3.0F, 0F, 0.7F);
        rot(armRight, 3.0F, 0F, -0.7F);
        armLeft2.xRot = 0F;
        armRight2.xRot = 0F;
        rot(legLeft, -0.2F, 0F, -0.1F);
        legLeft2.xRot = 0F;
        rot(legRight, -0.2F, 0F, 0.1F);
        legRight2.xRot = 0F;
        hideEquip = true;
        return 2.026F; // legs on the ground (her hair used to hold her up)
    }
}
