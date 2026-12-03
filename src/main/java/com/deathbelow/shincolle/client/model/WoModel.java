package com.deathbelow.shincolle.client.model;

import com.deathbelow.shincolle.client.renderer.ShipRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Wo-class carrier: poses from the original ModelCarrierWo (idle sway of cloak, tentacles and staff). */
public class WoModel extends HumanoidShipModel {
    private final ModelPart head, body, butt, boobL, boobR, ahoke, cloak1, cloak2, cloak3, staff;
    private final ModelPart armL, armL2, armR, armR2, legL, legL2, legR, legR2;
    private final ModelPart hairL1, hairL2, hairR1, hairR2, lc01, rc01;
    private final ModelPart t1l, t2l, t3l, t1r, t2r, t3r, tb1l, tb2l, tb3l, tb1r, tb2r, tb3r;

    public WoModel(ModelPart root) {
        super(root, 0.44F, 1.9F);
        head = part("head"); body = part("body_main"); butt = part("butt");
        boobL = part("boob_l"); boobR = part("boob_r"); ahoke = part("ahoke");
        cloak1 = part("cloak01"); cloak2 = part("cloak02"); cloak3 = part("cloak03"); staff = part("staff");
        armL = part("arm_left01"); armL2 = part("arm_left02"); armR = part("arm_right01"); armR2 = part("arm_right02");
        legL = part("leg_left01"); legL2 = part("leg_left02"); legR = part("leg_right01"); legR2 = part("leg_right02");
        hairL1 = part("hair_l01"); hairL2 = part("hair_l02"); hairR1 = part("hair_r01"); hairR2 = part("hair_r02");
        lc01 = part("equip_lc01"); rc01 = part("equip_rc01");
        t1l = part("equip_t01_l"); t2l = part("equip_t02_l"); t3l = part("equip_t03_l");
        t1r = part("equip_t01_r"); t2r = part("equip_t02_r"); t3r = part("equip_t03_r");
        tb1l = part("equip_tb01_l"); tb2l = part("equip_tb02_l"); tb3l = part("equip_tb03_l");
        tb1r = part("equip_tb01_r"); tb2r = part("equip_tb02_r"); tb3r = part("equip_tb03_r");
    }

    @Override
    protected void idleAndWalk(ShipRenderState state) {
        float f = state.walkAnimationPos;
        float f1 = Math.min(state.walkAnimationSpeed, 1.0F);
        float a = Mth.cos(state.ageInTicks * 0.08F);
        boolean run = f1 > 0.9F;
        float k1 = Mth.cos(f * 0.4F) * 0.5F * f1 - 0.349F;
        float k2 = Mth.cos(f * 0.4F + Mth.PI) * 0.5F * f1 - 0.349F;
        boobL.xRot = -a * 0.06F - 0.63F;
        boobR.xRot = -a * 0.06F - 0.63F;
        ahoke.yRot = a * 0.25F + 0.5236F;
        rot(armL, -0.3F, 0F, 0.24F);
        rot(armR, -0.3F, 0F, -0.24F);
        body.xRot = -0.1745F;
        butt.xRot = 0.5236F;
        rot(hairL1, -0.3F, 0F, -0.314F);
        rot(hairL2, 0.35F, 0F, 0.2618F);
        rot(hairR1, -0.3F, 0F, 0.314F);
        rot(hairR2, 0.35F, 0F, -0.2618F);
        legL.zRot = 0.052F;
        legR.zRot = -0.052F;
        cloak1.xRot = a * 0.05F + 0.2618F;
        cloak2.xRot = a * 0.1F + 0.1745F;
        cloak3.xRot = a * 0.15F + 0.2618F;
        staffAt(0F, 0F, 1.8326F, -0.7F, -1.7F, -1.4F);
        tentacles(a, false);
        if (run) {
            float fa = Mth.cos(state.ageInTicks * 0.3F);
            rot(armL, -0.6981F, 0.4F, 0F);
            rot(armR, -0.6981F, -0.4F, 0F);
            body.xRot = -0.349F;
            k1 = 0F;
            k2 = 0F;
            cloak1.xRot = fa * 0.1F + 1.2F;
            cloak2.xRot = fa * 0.25F;
            cloak3.xRot = fa * 0.15F;
            staffAt(1.3F, -0.182F, -1.2292F, 0.2F, -1F, -0.1F);
        }
        head.xRot += 0.2F;
        legL.xRot = k1;
        legR.xRot = k2;
        lc01.xRot = head.xRot;
        rc01.xRot = head.xRot;
    }

    private void staffAt(float x, float y, float z, float ox, float oy, float oz) {
        rot(staff, x, y, z);
        offset(staff, ox, oy, oz);
    }

    private void tentacles(float a, boolean still) {
        float m = still ? 0F : 1F;
        rot(t1l, a * 0.05F * m - 0.2618F, 0F, a * 0.05F * m - 0.2618F);
        rot(t2l, a * 0.1F * m, 0F, a * 0.1F * m);
        rot(t3l, a * 0.25F * m, 0F, a * 0.25F * m);
        rot(t1r, a * 0.05F * m - 0.2618F, 0F, -a * 0.05F * m + 0.2618F);
        rot(t2r, a * 0.1F * m, 0F, -a * 0.1F * m);
        rot(t3r, a * 0.25F * m, 0F, -a * 0.25F * m);
        rot(tb1l, -a * 0.05F * m + 0.2618F, 0F, a * 0.05F * m - 0.2618F);
        rot(tb2l, -a * 0.1F * m, 0F, a * 0.1F * m);
        rot(tb3l, -a * 0.25F * m, 0F, a * 0.25F * m);
        rot(tb1r, -a * 0.05F * m + 0.2618F, 0F, -a * 0.05F * m + 0.2618F);
        rot(tb2r, -a * 0.1F * m, 0F, -a * 0.1F * m);
        rot(tb3r, -a * 0.25F * m, 0F, -a * 0.25F * m);
    }

    /** Original sit: sideways on the ground, staff across her lap. */
    @Override
    protected float sitPose(ShipRenderState state) {
        if (!state.onWater) {
            // Her sitting pose dangles her legs into the water; on land she sits back with her knees up instead.
            return exhaustedPose(state);
        }
        float a = Mth.cos(state.ageInTicks * 0.08F);
        rot(armL, 0.4F, 0F, -0.32F);
        rot(armR, 0.34F, 0F, 0.5236F);
        rot(body, -0.349F, -1.57F, -0.0873F);
        head.xRot += -0.25F;
        head.yRot += 0.4F;
        legL.xRot = a * 0.3F - 1.0472F;
        legR.xRot = -a * 0.3F - 1.0472F;
        legL.zRot = 0.05236F;
        legR.zRot = -0.05236F;
        cloak1.xRot = a * 0.1F + 0.4F;
        cloak2.xRot = a * 0.15F;
        cloak3.xRot = a * 0.15F;
        resetStaff();
        staffAt(0.2F, 0F, -2.0F, 1.1F, -1.95F, -1.4F);
        return 0.6F;
    }

    private float staffX0 = Float.NaN, staffY0, staffZ0;

    private void resetStaff() {
        // The staff's own pivot (from the layer); offsets are added on top of it.
        ModelPart s = staff;
        if (Float.isNaN(staffX0)) {
            staffX0 = s.getInitialPose().x();
            staffY0 = s.getInitialPose().y();
            staffZ0 = s.getInitialPose().z();
        }
        s.x = staffX0;
        s.y = staffY0;
        s.z = staffZ0;
    }

    /** Original dead/bored pose: sitting slumped back, knees up, staff dropped beside her. */
    @Override
    protected float exhaustedPose(ShipRenderState state) {
        rot(head, 0F, 0F, 0F);
        boobL.xRot = -0.63F;
        boobR.xRot = -0.63F;
        ahoke.yRot = 0.5236F;
        rot(body, 0.2094F, 0F, 0F);
        butt.xRot = -0.4189F;
        offset(butt, 0F, 0F, -0.12F);
        rot(armL, -1.0472F, 0F, 0.4189F);
        rot(armL2, -0.1396F, 0F, 1.2915F);
        rot(armR, -0.8727F, 0F, -0.0873F);
        armR2.zRot = -1.1345F;
        rot(legL, -2.2689F, -0.2094F, -0.2094F);
        legL2.xRot = 1.7454F;
        offset(legL2, 0F, 0F, 0.3F);
        rot(legR, -2.2689F, 0F, 0.0873F);
        legR2.xRot = 1.5708F;
        offset(legR2, 0F, 0F, 0.3F);
        cloak1.xRot = 0.2618F;
        cloak2.xRot = -1.3963F;
        cloak3.xRot = -0.9425F;
        staffAt(1.309F, -0.5934F, -0.2094F, -0.3F, -1.5F, -1.7F);
        tentacles(0F, true);
        return 1.242F; // her shoes on the ground (computed from the original model; 0.41 left her hovering)
    }
}
