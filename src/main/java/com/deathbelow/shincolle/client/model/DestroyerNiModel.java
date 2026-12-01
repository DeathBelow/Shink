package com.deathbelow.shincolle.client.model;

import com.deathbelow.shincolle.client.renderer.ShipRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Destroyer Ni-class (walks on its arms): poses from the original ModelDestroyerNi. */
public class DestroyerNiModel extends AbyssalModel {
    private final ModelPart armL, armR, armL1, armR1, equip01, equip02, equip03, tailBack, tailEnd1;

    public DestroyerNiModel(ModelPart root) {
        super(root, 0.35F, new String[][] {{"face00"}, {"face01"}, {"face02"}});
        armL = part("arm_left");
        armR = part("arm_right");
        armL1 = part("arm_left01");
        armR1 = part("arm_right01");
        equip01 = part("equip01");
        equip02 = part("equip02");
        equip03 = part("equip03");
        tailBack = part("tail_back");
        tailEnd1 = part("tail_end1");
    }

    private void tail(float wave) {
        tailBack.xRot = wave * 0.2F;
        tailEnd1.xRot = wave * 0.2F;
        equip01.yRot = wave * 0.2F + 0.5F;
        equip02.zRot = wave * 0.3F + 1F;
        equip03.zRot = wave * 0.4F - 0.8F;
    }

    @Override
    protected float normalPose(ShipRenderState s, float wave) {
        back.xRot = 0.7854F;
        armL.yRot = -0.7F;
        armL.zRot = -1.2217F;
        armR.yRot = 0.7F;
        armR.zRot = 1.2217F;
        armL1.zRot = 1.4F;
        armR1.zRot = -1.4F;
        equip01.xRot = 1F;
        if (s.xRot != 0 || s.yRot != 0) {
            watch(s);
        }
        tail(wave);
        float a = Mth.cos(s.walkAnimationPos * 0.6662F) * 1.1F * Math.min(s.walkAnimationSpeed, 1.0F);
        armL.xRot = a - 0.5F;
        armR.xRot = -a - 0.5F;
        return 15.9F;
    }

    @Override
    protected float sitPose(ShipRenderState s, float wave) {
        tail(wave);
        back.xRot = -0.5236F;
        armL.xRot = -0.6981F;
        armL.yRot = -0.2618F;
        armL.zRot = -0.2618F;
        armR.xRot = -0.6981F;
        armR.yRot = 0.2618F;
        armR.zRot = 0.2618F;
        armL1.xRot = -1.9199F;
        armL1.zRot = -0.6981F;
        armR1.xRot = -1.9199F;
        armR1.zRot = 0.6981F;
        tailBack.xRot = wave * 0.1F + 0.2F;
        tailEnd1.xRot = wave * 0.1F + 0.2F;
        equip01.xRot = 2F;
        return 31.6F;
    }

    @Override
    protected float stopPose(ShipRenderState s, float wave) {
        neck.xRot = 0.3F;
        head.xRot = 0.3F;
        equip01.yRot = 0.5F;
        equip02.zRot = 1F;
        equip03.zRot = -0.8F;
        back.xRot = -0.3236F;
        armL.xRot = -1.4F;
        armL.yRot = -0.7F;
        armL.zRot = -0.2618F;
        armR.xRot = -1.4F;
        armR.yRot = 0.9F;
        armR.zRot = 0.2618F;
        armL1.zRot = 1.2F;
        armR1.zRot = -0.8F;
        tailBack.xRot = -0.1F;
        tailEnd1.xRot = 0.05F;
        equip01.xRot = 2F;
        return 30.8F;
    }
}
