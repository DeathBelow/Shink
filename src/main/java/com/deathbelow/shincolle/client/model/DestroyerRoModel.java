package com.deathbelow.shincolle.client.model;

import com.deathbelow.shincolle.client.renderer.ShipRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Destroyer Ro-class: poses from the original ModelDestroyerRo. */
public class DestroyerRoModel extends AbyssalModel {
    private final ModelPart headD01, tailBack, tailEnd, legRF, legLF, legRE, legLE, tube01;

    public DestroyerRoModel(ModelPart root) {
        super(root, 0.45F, new String[][] {{"face_l00", "face_r00"}, {"face_l01", "face_r01"}, {"face_l02", "face_r02"}});
        headD01 = part("head_d01");
        tailBack = part("tail_back");
        tailEnd = part("tail_end");
        legRF = part("leg_right_front");
        legLF = part("leg_left_front");
        legRE = part("leg_right_end");
        legLE = part("leg_left_end");
        tube01 = part("tube01");
    }

    @Override
    protected float normalPose(ShipRenderState s, float wave) {
        rot(back, -0.2618F, 0F, 0F);
        neck.xRot = 0.0873F;
        head.xRot = wave * 0.08F + 0.3F;
        headD01.xRot = wave * 0.05F + 0.7F;
        tube01.xRot = -0.8727F;
        if (s.xRot != 0 || s.yRot != 0) {
            watch(s);
            tailBack.yRot = s.yRot * -0.005F;
            tailEnd.yRot = s.yRot * -0.005F;
            tube01.xRot = s.xRot * -0.005F - 0.8727F;
            tube01.yRot = s.yRot * -0.005F;
        }
        float f = s.walkAnimationPos, f1 = Math.min(s.walkAnimationSpeed, 1.0F);
        if (f1 > 0.1F) {
            legRF.xRot = Mth.cos(f * 0.6662F) * 0.4F * f1 + 0.8F;
            legLF.xRot = Mth.cos(f * 0.6662F + Mth.PI) * 0.4F * f1 + 0.8F;
            legRE.xRot = Mth.sin(f * 0.6662F) * f1 + 0.5F;
            legLE.xRot = Mth.sin(f * 0.6662F + Mth.PI) * f1 + 0.5F;
        } else {
            legRF.xRot = wave * 0.3F + 0.8F;
            legLF.xRot = -wave * 0.3F + 0.8F;
            legRE.xRot = wave * 0.3F + 0.5F;
            legLE.xRot = -wave * 0.3F + 0.5F;
        }
        tailBack.xRot = wave * 0.1F - 0.1F;
        tailEnd.xRot = wave * 0.25F - 0.1F;
        return 18.0F;
    }

    @Override
    protected float sitPose(ShipRenderState s, float wave) {
        rot(back, -0.7F, 0F, 0F);
        neck.xRot = 0.0873F;
        head.xRot = wave * 0.08F + 0.35F;
        headD01.xRot = wave * 0.05F + 0.7F;
        legRF.xRot = -0.6981F;
        legLF.xRot = -0.6981F;
        legRE.xRot = 0.1745F;
        legLE.xRot = 0.1745F;
        tailBack.xRot = 0.5F;
        tailBack.yRot = wave * 0.3F;
        tailEnd.xRot = 0.6F;
        tailEnd.yRot = wave * 0.5F;
        tube01.xRot = -0.6F;
        return 17.8F;
    }

    @Override
    protected float stopPose(ShipRenderState s, float wave) {
        headD01.xRot = 0.7F;
        rot(neck, 0F, 0.1F, 0F);
        rot(head, 0.1F, 0.1F, 0F);
        rot(back, 0F, 3.1415F, 3.1415F); // belly up
        rot(legRF, 1.57F, -0.52F, 0F);
        rot(legLF, 1.57F, 0.52F, 0F);
        legRE.xRot = 1F;
        legLE.xRot = 1F;
        rot(tailBack, 0.1F, -0.15F, 0F);
        rot(tailEnd, 0.1F, -0.15F, 0F);
        rot(tube01, -0.8F, -0.12F, 0F);
        return 24.0F;
    }

    private static void rot(ModelPart p, float x, float y, float z) {
        p.xRot = x;
        p.yRot = y;
        p.zRot = z;
    }
}
